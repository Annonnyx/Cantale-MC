package fr.cantale.plugin.crate;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CrateBatchTest {
    @Test void onlySupportedStationsAndMainHand(){
        for(var type:CrateType.values()){
            boolean open=type==CrateType.RARE || type==CrateType.VOTE || type==CrateType.EPIC;
            assertEquals(open,CrateBatch.allowed(type,true,8,64));
            assertFalse(CrateBatch.allowed(type,false,8,64));
            assertFalse(CrateBatch.allowed(type,true,40,1));
            assertFalse(CrateBatch.allowed(type,true,9,1));
            assertFalse(CrateBatch.allowed(type,true,0,0));
        }
    }
    @Test void upgradesNeverOpenAgain(){
        var count=new AtomicInteger();
        var result=CrateBatch.rolls(4,()->{count.incrementAndGet();return CrateType.EPIC;});
        assertEquals(4,result.size());
        assertEquals(4,count.get());
        assertThrows(IllegalArgumentException.class,()->CrateBatch.rolls(-1,()->0));
    }
}
