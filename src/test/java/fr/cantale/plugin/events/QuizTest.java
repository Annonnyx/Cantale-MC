package fr.cantale.plugin.events;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class QuizTest {
    @Test void exactlyOneCorrectChoice() {
        for (var quiz : Quiz.BANK) {
            assertEquals(1, quiz.choices().stream().filter(quiz::accepts).count());
            assertFalse(quiz.accepts("réponse " + quiz.answer()));
            assertTrue(quiz.accepts(" " + quiz.answer().toUpperCase(java.util.Locale.ROOT) + " "));
        }
        assertTrue(Quiz.BANK.stream().anyMatch(q -> q.accepts("emeraude")));
    }
}
