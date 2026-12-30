package fr.cantale.plugin.discord;

import fr.cantale.plugin.database.SqlTransaction;
import java.sql.*;

/** Le même message Discord ne peut ni incrémenter deux fois ni être refusé par un second nœud. */
public final class CountingStore {
    private CountingStore() {}
    public record Decision(long value, long author, String outcome) {}

    public static Decision advance(Connection c, long channel, long message, long author, Long input,
                                   long initial, long previous) throws SQLException {
        return SqlTransaction.execute(c, () -> {
            String key="count/"+channel;
            if (!DiscordDelivery.claim(c,message,System.currentTimeMillis())) return null;
            if (BotStore.update(c,"UPDATE bot_state SET changed_ms=? WHERE state_key=?",System.currentTimeMillis(),key)==0
                    && BotStore.read(c,key)==null)
                BotStore.update(c,"INSERT INTO bot_state(state_key,payload,holder,lease_until,changed_ms) VALUES(?,?,'',0,?)",
                        key,initial+"/"+previous,System.currentTimeMillis());
            String[] parts=BotStore.read(c,key).split("/");
            long value=Long.parseLong(parts[0]), last=Long.parseLong(parts[1]);
            if (input==null || value==Long.MAX_VALUE || input!=value+1) return new Decision(value,last,"number");
            if (author==last) return new Decision(value,last,"author");
            BotStore.update(c,"UPDATE bot_state SET payload=? WHERE state_key=?",input+"/"+author,key);
            return new Decision(input,author,"ok");
        });
    }
}
