package fr.cantale.client.ui;

import com.google.gson.JsonObject;
import fr.cantale.client.net.BraiseSession;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import java.util.Locale;
import java.util.function.IntConsumer;
import static fr.cantale.client.net.BraiseSession.*;

/** Présente les vraies cases du menu Paper. Le clic vanilla garde son identifiant de fenêtre. */
public final class BraiseScreen extends ContainerScreen {
    private static final int PAPER=0xffffeed8, INK=0xff17120f, COPPER=0xffffa260, MUTE=0xffd5bdab, EDGE=0xff553b2b;
    private static final String[] SHORTCUTS={"Quêtes","Royaume","Réserve","Marché","Prestige","Événements"};
    private static final String[] COMMANDS={"quetes","r","cantale reserve","ah","prestige","events"};
    private static final String[] PERIODS={"Jour","Semaine","Mois","Saison"};
    private static final Identifier VALLEY=Identifier.fromNamespaceAndPath("cantale","textures/gui/vallee.png");
    private static final Identifier FORGE=Identifier.fromNamespaceAndPath("cantale","textures/gui/forge.png");
    private record Hit(int x,int y,int w,int h,IntConsumer action) {
        boolean has(double mx,double my){return mx>=x && my>=y && mx<x+w && my<y+h;}
    }
    private final List<Hit> hits = new ArrayList<>();
    private final JsonObject data;
    private final String kind;
    private final long start=System.currentTimeMillis();
    private int mx,my,page,pages=1;
    private String tab="",filter="";
    private boolean typing,shift;
    private int quantity;
    private String unitPrice="";
    private ItemStack saleStack=ItemStack.EMPTY;
    private static final java.util.regex.Pattern PROGRESS=java.util.regex.Pattern.compile("(\\d+)\\s*/\\s*(\\d+)");
    private int focusSlot=-1;
    private long nextClick;
    private int hoverSlot=-1;
    private long hoverSince;
    private String dragKey;
    private int dragY,dragHeight;
    private int relativeY;
    private boolean hoverTip(int slot,boolean over){
        if(!over)return false;
        long now=System.currentTimeMillis();
        if(hoverSlot!=slot){hoverSlot=slot;hoverSince=now;}
        return now-hoverSince>380;
    }

    public BraiseScreen(ContainerScreen old, Inventory player, JsonObject msg) {
        super(old.getMenu(), player, old.getTitle());
        data=msg;
        kind=string(msg,"kind");
    }
    public static boolean supports(String kind) {
        return switch(kind) {
            case "MainMenuUI","ProfileUI","PrestigeUI","StatisticsUI","KingdomPrestigeUI",
                 "QuestMainUI","QuestCategorySelectUI","QuestSoloUI","QuestFactionUI","CollectionMainUI",
                 "CollectionTiersUI","CollectionCategoryUI","FactionMainUI","FactionPermsUI","FactionMembersUI",
                 "FactionHomesUI","FactionWarpsUI","FactionClaimsUI","FactionBankUI","FactionBankHistoryUI",
                 "MemberActionUI","AuctionUI","MyAuctionListingsUI","ShopMainUI","ShopCategoryUI",
                 "CustomShopUI","EconomyUI","LeaderboardUI","LeaderboardCategoryUI","RewardReserveUI",
                 "ConfirmDialogUI","MondesUI","EventsUI","BraiseShopUI","TagCustomizationUI","QuestActivityUI" -> true;
            default -> false;
        };
    }
    public static String plain(String s) { return s.replaceAll("§.", "").strip(); }
    private String label(String s,int w){
        if(font.width(s)<=w) return s;
        return font.plainSubstrByWidth(s,Math.max(0,w-font.width("…")))+"…";
    }
    private void text(GuiGraphicsExtractor g,String s,int x,int y,int w,int color){
        g.text(font,label(s,w),x,y,color,false);
    }
    private void plate(GuiGraphicsExtractor g,int x,int y,int w,int h,int fill,int edge){
        g.fill(x,y,x+w,y+h,edge);
        g.fill(x+1,y+1,x+w-1,y+h-1,fill);
    }
    private boolean zone(int x,int y,int w,int h,IntConsumer click){
        var hit=new Hit(x,y,w,h,click);
        hits.add(hit);
        return hit.has(mx,my);
    }
    private void button(GuiGraphicsExtractor g,int x,int y,int w,String name,boolean selected,Runnable action){
        boolean over=zone(x,y,w,17,b->action.run());
        plate(g,x,y,w,17,over?0xff53321e:selected?0xff43281a:0xff2a1e17,selected||over?COPPER:EDGE);
        text(g,name,x+5,y+5,w-9,over||selected?COPPER:PAPER);
    }
    private void tab(String next){tab=next;focusSlot=-1;page=0;filter="";typing=false;}
    private void command(String cmd){
        onClose();
        if(minecraft.getConnection()!=null) minecraft.getConnection().sendCommand(cmd);
    }
    private void settings(){
        tab("Réglages");
    }
    private void classic(){
        minecraft.gui.setScreen(new ContainerScreen(menu,minecraft.player.getInventory(),getTitle()));
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int x,int y,float dt) {
        g.fillGradient(0,0,width,height,0xa80b0806,0xd4100c08);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float dt) {
        mx=mouseX;my=mouseY;hits.clear();
        int w=Math.min(684,width-14),h=Math.min(418,height-14);
        if(kind.equals("ConfirmDialogUI")){
            w=Math.min(422,w);
            h=Math.min(252,h);
        }else if(tab.isEmpty() && (emptyReserve() || kind.equals("EventsUI"))){
            h=Math.min(h,326);
        }
        int x=(width-w)/2,y=(height-h)/2+(on("reduceMotion")?0:Math.max(0,6-(int)((System.currentTimeMillis()-start)/22)));
        int end=x+w-7, bottom=y+h-7;
        boolean home=kind.equals("MainMenuUI") && tab.isEmpty(),wide=w>=460;
        int rail=wide?96:0;
        g.fill(x+3,y+4,x+w+3,y+h+4,0x77090503);
        plate(g,x,y,w,h,INK,0xff98603a);
        g.fill(x+1,y+1,x+w-1,y+24,0xff251a13);
        g.fill(x+1,y+24,x+w-1,y+25,EDGE);
        // Couronne à trois pointes.
        for(int i=0;i<13;i++){
            int top=(i==0||i==12||i==6)?0:Math.min(4,Math.min(i,Math.min(12-i,Math.abs(i-6)))*2);
            g.fill(x+8+i,y+7+top,x+9+i,y+15,COPPER);
        }
        g.fill(x+8,y+16,x+21,y+17,COPPER);
        text(g,"CANTALE",x+27,y+9,62,COPPER);
        String heading=!tab.isEmpty()?tab:home?"Accueil":plain(getTitle().getString()).replaceFirst("^\\[[^]]+\\] *","");
        text(g,heading,x+89,y+9,w-185,PAPER);
        button(g,end-83,y+4,62,"Classique",false,this::classic);
        button(g,end-17,y+4,17,"×",false,this::onClose);
        int left=x+7, top=y+30;
        if(kind.equals("ConfirmDialogUI")){
            drawConfirm(g,left,top,end-left,bottom-top);
            return;
        }
        if(wide){
            g.fill(x+rail,y+25,x+rail+1,y+h-1,EDGE);
            String[] sections={"Accueil","Royaume","Quêtes","Profil","Marché","Réserve","Boutique","Événements","Classements","Carte","Journal","Réglages"};
            String[] routes={"cantale","r","quetes","profile","ah","cantale reserve","boutique","events","top"};
            int count=Math.min(sections.length,(bottom-top-40)/19);
            for(int i=0;i<count;i++){
                int k=i;
                button(g,left,top+i*19,rail-13,sections[i],!tab.isEmpty()?tab.equals(sections[i]):i==sectionIndex(),()->{
                    if(k<routes.length) command(routes[k]);
                    else if(k==9){onClose(); minecraft.gui.setScreen(new MapScreen());}
                    else tab(sections[k]);
                });
            }
            if(count<11) button(g,left,bottom-37,rail-13,"Journal",tab.equals("Journal"),()->tab("Journal"));
            if(count<12) button(g,left,bottom-17,rail-13,"Réglages",tab.equals("Réglages"),this::settings);
            left+=rail;
        }
        int span=end-left;
        if(tab.equals("Mise en vente")){
            drawSale(g,left,top,span,bottom-top);
            return;
        }
        if(home){
            pages=1;page=0;
            drawHome(g,left,top,span,bottom-top);
            return;
        }else if(tab.isEmpty() && kind.equals("FactionMainUI") && h>=240){
            int bh=Math.clamp(h/4,62,92);
            banner(g,VALLEY,left,top,span,bh);
            g.fill(left,top,end,top+bh,0x98140e09);
            ItemStack emblem=menu.getSlot(4).getItem();
            g.item(emblem,left+9,top+6);
            text(g,slotTitle(4),left+33,top+10,span-116,PAPER);
            var info=details(emblem);
            for(int i=0;i<Math.min(4,info.size());i++)
                text(g,info.get(i),left+9+(i%2)*(span/2),top+28+14*(i/2),info.size()==1?span-20:span/2-14,COPPER);
            button(g,end-80,top+6,74,"Territoire",false,()->{onClose();minecraft.gui.setScreen(new MapScreen());});
            top+=bh+4;
        }else if(tab.isEmpty() && (kind.equals("EventsUI") || emptyReserve())){
            int bh=emptyReserve()?bottom-top-21:Math.clamp(h/3,58,128);
            boolean events=kind.equals("EventsUI");
            banner(g,events?VALLEY:FORGE,left,top,span,bh);
            g.fillGradient(left,top,end,top+bh,0x65140e09,0xee140e09);
            g.fill(left,top,left+2,top+bh,COPPER);
            var icon=menu.getSlot(events?4:22).getItem();
            g.item(icon,left+9,top+7);
            text(g,events?slotTitle(4):"Ta réserve est vide",left+32,top+11,span-40,PAPER);
            var lines=events?details(icon):List.of("Le surplus de tes récompenses arrive ici.",
                    "Retrait uniquement · aucun dépôt");
            int lineY=top+28;
            for(String line:lines){
                for(var part:font.split(Component.literal(line),span-22)){
                    if(lineY+10>top+bh-2)break;
                    g.text(font,part,left+10,lineY,lineY==top+28?COPPER:PAPER,true);
                    lineY+=12;
                }
            }
            top+=bh+6;
        }else if(tab.isEmpty()){
            int bh=h>=300?37:19;
            banner(g,FORGE,left,top,span,bh);
            g.fill(left,top,end,top+bh,0xa819100a);
            int search=Math.min(142,span/2);
            text(g,heading,left+6,top+(bh>=34?6:5),span-search-14,PAPER);
            if(bh>=34)text(g,subtitle(),left+6,top+20,span-search-14,COPPER);
            button(g,end-search-2,top+(bh-17)/2,search,filter.isEmpty()?(typing?"Rechercher  _":"Rechercher…"):filter+(typing?"_":""),
                    typing,()->{typing=true;page=0;});
            top+=bh+4;
        }
        int foot=bottom-17;
        if(tab.equals("Réglages")) drawSettings(g,left,top,span,foot-top-3);
        else if(tab.equals("Affichage")) drawLayout(g,left,top,span,foot-top-3);
        else if(tab.equals("Journal")) drawHistory(g,left,top,span,foot-top-3);
        else if(emptyReserve()){page=0;pages=1;}
        else if(kind.equals("FactionPermsUI") && slotTitle(7).equals("Vue par grade"))
            drawPermissions(g,left,top,span,foot-top-3);
        else {
            int room=foot-top-3;
            boolean preview=span>=410 && room>=130 && (kind.equals("BraiseShopUI")
                    || kind.equals("ProfileUI") && !slotTitle(21).isEmpty()
                    || kind.equals("MainMenuUI") || kind.equals("PrestigeUI"));
            int side=preview?Math.min(146,span/3):0;
            drawCards(g,left,top,span-side,room);
            if(preview)drawPreview(g,end-side+4,top,side-4,room);
        }
        if(!tab.isEmpty()){
            button(g,left,foot,64,"‹ Retour",false,()->tab(tab.equals("Affichage")?"Réglages":""));
            if(tab.equals("Réglages") || tab.equals("Affichage"))
                text(g,synced()?"Synchronisé":"Enregistrement…",left+70,foot+5,span-172,COPPER);
        }
        else {
            int cursor=left, last=menu.getRowCount()*9;
            if(slotTitle(last-9).equals("Retour")){
                button(g,cursor,foot,54,"‹ Retour",false,()->click(last-9,0));
                cursor+=58;
            }
            if(slotTitle(last-1).equals("Actualiser")){
                button(g,cursor,foot,65,"Actualiser",false,()->click(last-1,0));
                cursor+=69;
            }
            int space=end-cursor-(pages>1?100:0);
            if(!wide){
                if(space>=56)button(g,cursor,foot,56,"Réglages",false,this::settings);
                if(space>=112)button(g,cursor+60,foot,52,"Journal",false,()->tab("Journal"));
            }else if(space>=105)text(g,kind.equals("ShopCategoryUI")?"Clic droit · vendre   /   Maj · pile":"Braise  /  Saison 1",cursor+4,foot+5,space-6,MUTE);
        }
        if(pages>1){
            button(g,end-96,foot,21,"‹",false,()->page=Math.max(0,page-1));
            text(g,(page+1)+" / "+pages,end-69,foot+5,45,COPPER);
            button(g,end-21,foot,21,"›",false,()->page=Math.min(pages-1,page+1));
        }
    }

    private void startSale(){
        saleStack=minecraft.player.getMainHandItem().copy();
        quantity=saleStack.getCount();
        unitPrice="";
        tab("Mise en vente");
        typing=true;
    }
    private void drawSale(GuiGraphicsExtractor g,int x,int y,int w,int h){
        int cw=Math.min(326,w),a=x+(w-cw)/2;
        if(h>=222){
            int artH=Math.min(108,h-166);
            banner(g,FORGE,a,y,cw,artH);
            text(g,"HÔTEL DES VENTES    /    LOT ENTIER",a+10,y+artH-17,cw-16,COPPER);
            h-=artH;y+=artH;
        }
        String name=saleStack.isEmpty()?"Tiens un objet en main principale":plain(saleStack.getHoverName().getString());
        plate(g,a,y,cw,28,0xff302218,EDGE);
        g.item(saleStack,a+6,y+6);
        text(g,name,a+29,y+10,cw-36,PAPER);
        button(g,a,y+h-18,72,"‹ Retour",false,()->tab(""));
        if(saleStack.isEmpty())return;
        int b=y+35;
        text(g,"Quantité du lot",a,b+5,cw-125,MUTE);
        button(g,a+cw-123,b,20,"−",false,()->quantity=Math.max(1,quantity-1));
        text(g,Integer.toString(quantity),a+cw-97,b+5,23,PAPER);
        button(g,a+cw-73,b,20,"+",false,()->quantity=Math.min(saleStack.getCount(),quantity+1));
        button(g,a+cw-49,b,49,"Tout",false,()->quantity=saleStack.getCount());
        button(g,a,b+24,cw,"Prix unitaire en Cantox    "+unitPrice+(typing?"_":""),typing,()->typing=true);
        double value=unitPrice.isEmpty()?0:Double.parseDouble(unitPrice);
        text(g,"Total   "+new java.math.BigDecimal(unitPrice.isEmpty()?"0":unitPrice)
                .multiply(java.math.BigDecimal.valueOf(quantity)).stripTrailingZeros().toPlainString()+" Cantox",a,b+51,cw,COPPER);
        if(h>=144)text(g,"Taxe et montant net à vérifier avant publication.",a,b+67,cw,MUTE);
        if(h>=184){
            g.fill(a,b+88,a+cw,b+89,EDGE);
            text(g,"Ton acheteur récupère tout le lot en un achat.",a,b+101,cw,MUTE);
            text(g,"La mise en vente nécessite ta confirmation.",a,b+115,cw,MUTE);
        }
        if(value>0 && ItemStack.matches(saleStack,minecraft.player.getMainHandItem()))
            button(g,a+cw-126,y+h-18,126,"Vérifier le lot  ›",true,()->command("ah sell "+quantity+" "+unitPrice));
    }

    private void drawHome(GuiGraphicsExtractor g,int x,int y,int w,int h){
        int bh=Math.clamp(h*42/100,62,150);
        int right=x+w,bottom=y+h;
        banner(g,VALLEY,x,y,w,bh);
        int split=x+w*3/5;
        g.fill(x,y,split,y+bh,0x91130d08);
        g.fill(x,y,x+2,y+bh,COPPER);
        int margin=bh>=98?12:6, tx=x+margin,tw=split-tx-6;
        int line=y+margin;
        text(g,"SAISON  1    /    PRESTIGE  "+string(data,"tier"),tx,line,tw,COPPER);
        line+=bh>=98?20:12;
        text(g,minecraft.player.getName().getString()+"   ·   "+string(data,"kingdom"),tx,line,tw,PAPER);
        line+=bh>=98?16:12;
        text(g,string(data,"balance")+" Cantox   ·   "+string(data,"crowns")+" Couronnes",tx,line,tw,MUTE);
        if(bh>=98){
            int qy=y+bh-45;
            text(g,quest.isEmpty()?"Choisis une quête à suivre":quest+"   "+done+" / "+goal,tx,qy,tw,PAPER);
            g.fill(tx,qy+12,tx+tw,qy+14,0xff523725);
            if(goal>0)g.fill(tx,qy+12,tx+Math.clamp((long)tw*done/goal,0,tw),qy+14,COPPER);
        }
        int n=get("shortcut")%6;
        button(g,tx,y+bh-24,tw/2-2,SHORTCUTS[n]+"  ›",true,()->command(COMMANDS[n]));
        button(g,tx+tw/2+2,y+bh-24,tw/2-2,"Réserve · "+string(data,"rewards"),false,()->command("cantale reserve"));
        InventoryScreen.extractEntityInInventoryFollowsMouse(g,split,y+2,right,y+bh-2,Math.min(62,(bh-8)/2),
                0.06f,on("reduceMotion")?split+(right-split)/2:mx,on("reduceMotion")?y+20:my,minecraft.player);
        int top=y+bh+6;
        int[] slots={38,42,40,11,14,16,10,13,43};
        String[] names={"Quêtes","Prestige","Collections","Royaume","Homes","Mondes","Marché","Hôtel des ventes","Boutique"};
        String[] sections={"Progression","Territoires","Commerce"};
        int cw=(w+4)/3;
        int row=Math.clamp((bottom-top-38)/3,17,36);
        for(int i=0;i<3;i++){
            int a=x+i*cw;
            text(g,sections[i],a+2,top+2,cw-8,COPPER);
            g.fill(a,top+13,a+cw-5,top+14,EDGE);
            for(int j=0;j<3;j++){
                int k=i*3+j,slot=slots[k],b=top+17+j*row;
                if(b+row>bottom-19)break;
                var icon=menu.getSlot(slot).getItem();
                boolean over=zone(a,b,cw-4,row-1,button->click(slot,0));
                if(over)g.fill(a,b,a+cw-4,b+row-1,0xff453124);
                if(!icon.isEmpty())g.item(icon,a+3,b+(row-16)/2);
                text(g,names[k],a+23,b+(row-8)/2,cw-29,over?COPPER:PAPER);
                if(hoverTip(slot,over))g.setTooltipForNextFrame(font,icon,mx,my);
            }
        }
        if(bottom-(top+17+3*row)>46){
            var latest=history();
            int b=top+21+3*row;
            g.fill(x,b,right,b+20,0xff2a1e17);
            text(g,latest.isEmpty()?"Journal  ·  Aucune alerte en attente":latest.getFirst(),x+6,b+6,w-12,MUTE);
            zone(x,b,w,20,k->tab("Journal"));
        }
        button(g,x,bottom-17,cw-4,"Tout le menu",false,()->tab("Services"));
        button(g,x+cw,bottom-17,cw-4,"Journal",false,()->tab("Journal"));
        button(g,x+2*cw,bottom-17,cw-4,"Réglages",false,this::settings);
    }

    private void drawLayout(GuiGraphicsExtractor g,int x,int y,int w,int h){
        pages=1;
        text(g,"Fais glisser les éléments. Les hauteurs restent proportionnelles.",x,y+2,w,COPPER);
        int top=y+17,area=h-44;
        plate(g,x,top,w,area,0xff251b13,EDGE);
        banner(g,VALLEY,x+1,top+1,w-2,area-2);
        g.fill(x+1,top+1,x+w-1,top+area-1,0x60160c07);
        int side=Math.clamp(w/4,62,106);
        boolean left=on("left");
        String[] keys={"mapY","hudY","toastY"};
        String[] titles={"Minicarte","Territoire","Alertes"};
        for(int i=0;i<3;i++){
            String key=keys[i];
            int a=i==2?x+(w-side)/2:(i==0)==left?x+5:x+w-side-5;
            int range=Math.max(1,area-31);
            int b=top+5+range*(key.equals(dragKey)?relativeY:get(key))/100;
            boolean over=zone(a,b,side,21,k->{
                dragKey=key;dragY=top+15;dragHeight=range;relativeY=get(key);
            });
            plate(g,a,b,side,21,0xff3f291a,over||key.equals(dragKey)?COPPER:EDGE);
            text(g,titles[i],a+6,b+6,side-10,PAPER);
        }
        button(g,x,y+h-20,w/2-2,"Inverser les côtés",false,()->toggle("left"));
        button(g,x+w/2+2,y+h-20,w/2-2,"Disposition initiale",false,()->{
            set("left",0);set("hudY",0);set("mapY",0);set("toastY",100);set("scale",100);
        });
    }

    private void banner(GuiGraphicsExtractor g,Identifier art,int x,int y,int w,int h){
        int sourceHeight=Math.max(h,w*9/16);
        g.enableScissor(x,y,x+w,y+h);
        g.blit(RenderPipelines.GUI_TEXTURED,art,x,y-(sourceHeight-h)/2,0,0,w,sourceHeight,w,sourceHeight);
        g.fillGradient(x,y,x+w,y+h,0x11150904,0x99180d08);
        g.disableScissor();
    }
    private int sectionIndex(){
        if(kind.startsWith("Faction")||kind.startsWith("Kingdom"))return 1;
        if(kind.startsWith("Quest")||kind.startsWith("Collection"))return 2;
        if(kind.startsWith("Leaderboard"))return 8;
        return switch(kind){
            case "MainMenuUI"->0;
            case "ProfileUI","PrestigeUI","StatisticsUI"->3;
            case "AuctionUI","MyAuctionListingsUI","ShopMainUI","ShopCategoryUI"->4;
            case "RewardReserveUI"->5;
            case "BraiseShopUI","CustomShopUI"->6;
            case "EventsUI"->7;
            default->-1;
        };
    }
    private String subtitle(){
        return switch(kind){
            case "AuctionUI","MyAuctionListingsUI"->"Lots entiers · prix total en Cantox";
            case "RewardReserveUI"->"Retrait uniquement · aucun dépôt";
            case "BraiseShopUI"->"Apparence et confort";
            case "EventsUI"->"Programme et inscriptions";
            case "FactionMainUI"->"Vue d’ensemble · "+slotTitle(4);
            case "FactionPermsUI"->slotTitle(7).equals("Vue par grade")
                    ?"Choisis un grade, puis un droit à modifier":"Sélectionne un grade ou ouvre le tableau comparatif";
            case "QuestMainUI"->"Journal personnel et de royaume";
            case "LeaderboardCategoryUI"->slotTitle(4);
            case "ShopCategoryUI"->slotTitle(6)+" · Maj pour la pile";
            default->"Cantale   /   Saison 1";
        };
    }
    private String slotTitle(int slot){
        var stack=menu.getSlot(slot).getItem();
        return stack.isEmpty()?"":plain(stack.getHoverName().getString());
    }
    private List<String> details(ItemStack stack){
        return stack.getOrDefault(DataComponents.LORE,ItemLore.EMPTY).lines().stream()
                .map(line->plain(line.getString())).filter(s->!s.isBlank()).toList();
    }

    private void drawConfirm(GuiGraphicsExtractor g,int x,int y,int w,int h){
        int cw=Math.min(340,w-12), left=x+(w-cw)/2;
        int bh=Math.clamp(h/3,28,66);
        banner(g,FORGE,left,y,cw,bh);
        text(g,"Vérifie avant de confirmer",left+9,y+bh-15,cw-16,PAPER);
        var lines=details(menu.getSlot(4).getItem());
        int at=y+bh+8;
        var preview=menu.getSlot(13).getItem();
        if(!slotTitle(13).isBlank() && h-bh>=99){
            plate(g,left,at,cw,26,0xff302218,EDGE);
            g.item(preview,left+6,at+5);
            g.itemDecorations(font,preview,left+6,at+5);
            text(g,slotTitle(13),left+29,at+9,cw-40,COPPER);
            if(mx>=left && mx<left+cw && my>=at && my<at+26)g.setTooltipForNextFrame(font,preview,mx,my);
            at+=33;
        }
        for(var line:lines)for(var part:font.split(Component.literal(line),cw-18)){
            if(at+11>y+h-23)break;
            g.text(font,part,left+9,at,PAPER,false);
            at+=12;
        }
        if(lines.isEmpty() || slotTitle(11).isEmpty() || slotTitle(15).isEmpty())return;
        int half=(cw-6)/2;
        button(g,left,y+h-18,half,"Annuler",false,()->click(15,0));
        button(g,left+half+6,y+h-18,half,"Confirmer",true,()->click(11,0));
    }

    private void drawPreview(GuiGraphicsExtractor g,int x,int y,int w,int h){
        boolean shop=kind.equals("BraiseShopUI");
        int bh=Math.min(156,h-36);
        plate(g,x,y,w,h,0xff241a14,EDGE);
        g.fillGradient(x+1,y+1,x+w-1,y+bh,0xff402a1b,0xff1d1610);
        int middle=x+w/2, bottom=y+bh-8;
        g.fill(middle-27,bottom-1,middle+27,bottom+1,0xff945533);
        String selected=focusSlot<0?"":slotTitle(focusSlot);
        if(shop && selected.startsWith("Cape")){
            int tint=selected.contains("Royale")?0xff9d234a:selected.contains("Bannière")?0xffc9a227:0xfff4ede4;
            int a=x+8,b=y+12;
            g.fill(a,b,a+19,b+28,tint);
            g.fill(a+2,b+2,a+17,b+25,0xff593029);
            g.fill(a+4,b+4,a+15,b+23,tint);
            g.fill(a+8,b+7,a+11,b+19,0xffeac07e);
            g.fill(a+5,b+11,a+14,b+14,0xffeac07e);
        }
        if(shop && selected.startsWith("Aura")){
            int tint=selected.contains("Aurore")?0xff61e4cf:selected.contains("Or")?0xffffda63:COPPER;
            double spin=on("reduceMotion")?0:(System.currentTimeMillis()-start)*0.001;
            for(int i=0;i<19;i++){
                double phase=i*2.39+spin;
                int a=middle+(int)(Math.cos(phase)*w*.36), b=bottom-7-(i*41%(bh-24));
                g.fill(a,b,a+2,b+2,tint);
            }
        }
        InventoryScreen.extractEntityInInventoryFollowsMouse(g,x+3,y+5,x+w-3,bottom,Math.min(54,(bh-20)/2),
                0.06f,on("reduceMotion")?middle:mx,on("reduceMotion")?y+bh/3:my,minecraft.player);
        String name=minecraft.player.getName().getString();
        if(shop && selected.startsWith("Titre"))text(g,selected,x+7,y+6,w-14,COPPER);
        text(g,shop && !selected.isEmpty()?selected:name,x+7,y+bh+5,w-14,COPPER);
        if(shop) text(g,"Aperçu · survole",x+7,y+bh+18,w-14,MUTE);
        else text(g,"Mon personnage",x+7,y+bh+18,w-14,MUTE);
        if(h>=bh+57) button(g,x+6,y+h-23,w-12,shop?"Mon pass":"Mon profil",false,()->command(shop?"pass":"profile"));
    }

    private void drawPermissions(GuiGraphicsExtractor g,int x,int y,int w,int h){
        int cell=Math.min(70,w/6),startCol=x+w-cell*4;
        button(g,x,y,startCol-x-3,"Par grade",false,()->click(7,0));
        for(int i=0;i<4;i++){
            int slot=i+1;
            String name=slotTitle(slot);
            button(g,startCol+i*cell,y,cell-2,name.replace("▶","").strip(),name.contains("▶"),()->click(slot,0));
        }
        var available=new ArrayList<Integer>();
        for(int i=9;i<45;i++) if(!slotTitle(i).isBlank() && matches(menu.getSlot(i).getItem()))available.add(i);
        int count=Math.max(1,(h-20)/18),first=paginate(available.size(),count);
        for(int i=0;i<count && i+first<available.size();i++){
            int slot=available.get(i+first),top=y+20+i*18;
            var item=menu.getSlot(slot).getItem();
            boolean over=zone(x,top,w,17,b->{
                int grade=mx<startCol?0:Math.min(4,1+(mx-startCol)/cell);
                if(grade!=0 && !slotTitle(grade).contains("▶"))click(grade,0);
                else click(slot,b);
            });
            g.fill(x,top,x+w,top+17,over?0xff533221:i%2==0?0xff2b211b:0xff211912);
            text(g,slotTitle(slot),x+4,top+5,startCol-x-8,PAPER);
            var lines=details(item);
            for(int col=0;col<Math.min(4,lines.size());col++){
                boolean yes=lines.get(col).endsWith("Oui");
                int a=startCol+col*cell;
                if(slotTitle(col+1).contains("▶"))g.fill(a,top,a+cell-2,top+17,0x33ffa260);
                text(g,yes?"Oui":"Non",a+cell/2-9,top+5,cell-6,yes?0xffb9db91:0xffdc9884);
            }
            if(mx<startCol && hoverTip(slot,over))g.setTooltipForNextFrame(font,item,mx,my);
        }
    }

    private boolean matches(ItemStack stack){
        if(filter.isBlank())return true;
        String needle=filter.toLowerCase(Locale.ROOT);
        if(plain(stack.getHoverName().getString()).toLowerCase(Locale.ROOT).contains(needle))return true;
        return details(stack).stream().anyMatch(line->line.toLowerCase(Locale.ROOT).contains(needle));
    }
    private int paginate(int total,int count){
        pages=Math.max(1,(total+count-1)/count);
        page=Math.clamp(page,0,pages-1);
        return page*count;
    }
    private boolean emptyReserve(){
        return kind.equals("RewardReserveUI") && slotTitle(22).equals("Aucune récompense en attente")
                && slotTitle(48).isBlank();
    }
    private void drawCards(GuiGraphicsExtractor g,int x,int y,int w,int h){
        var slots=new ArrayList<Integer>();
        for(int s=0;s<menu.getRowCount()*9;s++){
            var stack=menu.getSlot(s).getItem();
            if(stack.isEmpty())continue;
            String name=plain(stack.getHoverName().getString());
            if(name.isBlank() || kind.equals("MainMenuUI") && s==4
                    || kind.equals("FactionMainUI") && height>=254 && s==4)continue;
            int offset=menu.getRowCount()*9-s;
            if(offset==5 && name.equals("Fermer") || offset==1 && name.equals("Actualiser")
                    || offset==9 && name.equals("Retour") || s==4 && kind.equals("EventsUI"))continue;
            if(!matches(stack))continue;
            slots.add(s);
        }
        boolean market=kind.equals("AuctionUI")||kind.equals("MyAuctionListingsUI");
        boolean ranks=kind.equals("LeaderboardCategoryUI");
        boolean questCard=kind.startsWith("Quest")||kind.startsWith("Collection")||kind.endsWith("PrestigeUI");
        int cols=ranks?1:Math.clamp(w/(market?176:142),1,3);
        boolean showDetails=w>=372 && h>=244 && !ranks;
        if(showDetails)h-=58;
        int rowH=ranks?24:market && h>=138?46:h>=107?38:29;
        int rows=Math.max(1,h/rowH);
        int cw=(w+4)/cols, per=rows*cols,first=paginate(slots.size(),per);
        if(slots.isEmpty())text(g,"Aucun résultat",x+6,y+8,w-12,MUTE);
        if(showDetails && !slots.isEmpty() && !slots.subList(first,Math.min(first+per,slots.size())).contains(focusSlot))
            focusSlot=slots.get(first);
        for(int i=0;i<per && first+i<slots.size();i++){
            int slot=slots.get(first+i);
            ItemStack stack=menu.getSlot(slot).getItem();
            int a=x+i%cols*cw,b=y+i/cols*rowH;
            boolean over=zone(a,b,cw-4,rowH-3,button->{
                if(kind.equals("AuctionUI") && slot==30)startSale();
                else if(kind.equals("FactionMainUI") && slot==17){onClose();minecraft.gui.setScreen(new MapScreen());}
                else click(slot,button);
            });
            plate(g,a,b,cw-4,rowH-3,over?0xff483021:0xff281e17,over?COPPER:EDGE);
            int color=stack.getItem().toString().endsWith("lime_dye")?0xffa4cd81:COPPER;
            g.fill(a+1,b+3,a+3,b+rowH-6,color);
            g.item(stack,a+7,b+(rowH-19)/2);
            g.itemDecorations(font,stack,a+7,b+(rowH-19)/2);
            String name=plain(stack.getHoverName().getString());
            var lines=details(stack);
            if(over){
                focusSlot=slot;
                if((!showDetails || lines.size()>2 || lines.stream().anyMatch(line->font.width(line)>w-44))
                        && hoverTip(slot,true))g.setTooltipForNextFrame(font,stack,mx,my);
            }
            if(ranks){
                text(g,name,a+28,b+7,cw/2-31,over?COPPER:PAPER);
                if(!lines.isEmpty())text(g,lines.getFirst(),a+cw/2,b+7,cw/2-9,COPPER);
                continue;
            }
            boolean detail=rowH>=35&&!lines.isEmpty();
            text(g,name,a+28,b+(detail?6:9),cw-37,over?COPPER:PAPER);
            if(detail){
                String note=lines.getFirst();
                if(market && lines.size()>=4){
                    String seller="";
                    for(String line:lines){
                        if(line.startsWith("Total :"))note=line;
                        if(line.startsWith("Vendeur :"))seller=line;
                    }
                    if(rowH>=46)text(g,seller,a+28,b+29,cw-37,MUTE);
                } else if(kind.equals("ShopCategoryUI") && slotTitle(6).contains("vente")){
                    for(String s:lines)if(s.startsWith("Vente ")) {note=s;break;}
                }
                text(g,note,a+28,b+18,cw-37,market?COPPER:MUTE);
            }
            if(questCard) for(String line:lines){
                var match=PROGRESS.matcher(line);
                if(!match.find())continue;
                double ratio=Double.parseDouble(match.group(1))/Math.max(1,Double.parseDouble(match.group(2)));
                int end=a+28+(int)(Math.min(1,ratio)*(cw-39));
                g.fill(a+28,b+rowH-8,a+cw-11,b+rowH-6,0xff503728);
                g.fill(a+28,b+rowH-8,end,b+rowH-6,ratio>=1?0xffa4cd81:COPPER);
                break;
            }
        }
        if(showDetails && !slots.isEmpty()){
            var selected=menu.getSlot(focusSlot).getItem();
            int top=y+h+3;
            plate(g,x,top,w,50,0xff261b14,EDGE);
            g.fill(x,top,x+2,top+50,COPPER);
            g.item(selected,x+9,top+16);
            text(g,slotTitle(focusSlot),x+34,top+7,w-42,COPPER);
            var lines=details(selected);
            if(!lines.isEmpty())text(g,lines.getFirst(),x+34,top+20,w-42,PAPER);
            if(lines.size()>1)text(g,lines.get(1),x+34,top+32,w-42,MUTE);
        }
    }
    private void drawSettings(GuiGraphicsExtractor g,int x,int y,int w,int h){
        button(g,x,y,w,"Disposition du HUD   ›",false,()->tab("Affichage"));
        y+=22;h-=22;
        String[] keys={"classic","left","scale","hideMap","hideCoords","hideQuest","period","shortcut","muteEvents","reduceMotion"};
        String[] names={"Menus classiques","Minicarte à gauche","Taille de la carte","Masquer la carte","Masquer X et Z","Masquer la quête","Quête suivie","Raccourci","Couper les rappels","Réduire les effets"};
        int cols=w>=374?2:1,rows=Math.max(1,h/21),first=paginate(keys.length,cols*rows),cw=(w+4)/cols;
        for(int i=0;i<cols*rows&&first+i<keys.length;i++){
            String k=keys[first+i];
            String value=switch(k){
                case "scale" -> get(k)+" %";
                case "period" -> PERIODS[get(k)%4];
                case "shortcut" -> SHORTCUTS[get(k)%6];
                default -> on(k)?"Oui":"Non";
            };
            button(g,x+i%cols*cw,y+i/cols*21,cw-4,names[first+i]+"   ·   "+value,on(k),()->{
                switch(k){
                    case "scale" -> set(k,get(k)>=120?70:get(k)+10);
                    case "period" -> set(k,(get(k)+1)%4);
                    case "shortcut" -> set(k,(get(k)+1)%6);
                    default -> toggle(k);
                }
            });
        }
    }
    private void drawHistory(GuiGraphicsExtractor g,int x,int y,int w,int h){
        var log=history();
        int rows=Math.max(1,h/22),first=paginate(log.size(),rows);
        if(log.isEmpty())text(g,"Aucune notification reçue",x+6,y+6,w-12,MUTE);
        for(int i=0;i<rows&&i+first<log.size();i++){
            String message=log.get(i+first);
            int b=y+i*22;
            plate(g,x,b,w,19,0xff2b211b,EDGE);
            text(g,message,x+6,b+6,w-12,PAPER);
            if(mx>=x&&mx<x+w&&my>=b&&my<b+19)g.setTooltipForNextFrame(net.minecraft.network.chat.Component.literal(message),mx,my);
        }
    }
    private void click(int slot,int button){
        if(kind.equals("RewardReserveUI") && (shift || button!=0))return;
        if(minecraft.player==null || minecraft.gameMode==null || minecraft.player.containerMenu!=menu
                || !menu.getCarried().isEmpty() || System.currentTimeMillis()<nextClick)return;
        nextClick=System.currentTimeMillis()+180;
        minecraft.gameMode.handleContainerInput(menu.containerId,slot,button,shift && kind.equals("ShopCategoryUI")?ContainerInput.QUICK_MOVE:ContainerInput.PICKUP,minecraft.player);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        typing=false;
        shift=e.hasShiftDown();
        // Les événements d'entrée 26.3 utilisent SDL. Les paquets de conteneur utilisent 0 et 1.
        int button=switch(e.button()){
            case InputConstants.MOUSE_BUTTON_LEFT -> 0;
            case InputConstants.MOUSE_BUTTON_RIGHT -> 1;
            default -> -1;
        };
        if(button>=0)for(var hit:hits)if(hit.has(e.x(),e.y())){hit.action().accept(button);break;}
        return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e){
        if(dragKey!=null){set(dragKey,relativeY);dragKey=null;}
        return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(dragKey!=null)relativeY=Math.clamp((int)((e.y()-dragY)*100/dragHeight),0,100);
        return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        page=Math.clamp(page-(int)Math.signum(dy),0,pages-1);return true;
    }
    @Override public boolean charTyped(CharacterEvent e) {
        if(tab.equals("Mise en vente")){
            if(typing){
                String next=unitPrice+e.codepointAsString().replace(',','.');
                if(next.matches("[0-9]{1,9}([.][0-9]{0,2})?"))unitPrice=next;
            }
            return true;
        }
        if(typing && e.codepoint()>=32 && filter.length()<40){filter+=e.codepointAsString();page=0;}
        return true;
    }
    @Override public boolean keyPressed(KeyEvent event){
        int key=event.key();
        if(tab.equals("Mise en vente")){
            if(key==InputConstants.KEY_BACKSPACE && !unitPrice.isEmpty())unitPrice=unitPrice.substring(0,unitPrice.length()-1);
            if(key==InputConstants.KEY_ESCAPE)tab("");
            return true;
        }
        if(typing){
            if(key==InputConstants.KEY_BACKSPACE&&!filter.isEmpty())filter=filter.substring(0,filter.offsetByCodePoints(filter.length(),-1));
            if(key==InputConstants.KEY_ESCAPE){filter="";typing=false;}
            if(key==InputConstants.KEY_RETURN || key==InputConstants.KEY_NUMPADENTER)typing=false;
            return true;
        }
        if(key==InputConstants.KEY_ESCAPE&&!tab.isEmpty()){tab("");return true;}
        if(key==InputConstants.KEY_ESCAPE||minecraft.options.keyInventory.matches(event))onClose();
        if(key==InputConstants.KEY_RIGHT||key==InputConstants.KEY_LEFT)page=Math.clamp(page+(key==InputConstants.KEY_RIGHT?1:-1),0,pages-1);
        return true;
    }
}
