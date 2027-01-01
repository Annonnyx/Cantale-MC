package fr.cantale.plugin.tutorial;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GuideContrastTest {
    @Test void everyPageUsesBrightHeadingAndBody() {
        for(int i=0;i<100;i+=10){
            String page=TutorialManager.getTutorialMessage(i);
            assertTrue(page.startsWith("&e&l"));
            assertTrue(page.contains("&f"));
            assertFalse(page.contains("&1") || page.contains("&8"));
        }
    }
}
