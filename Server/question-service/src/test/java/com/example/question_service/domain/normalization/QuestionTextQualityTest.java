package com.example.question_service.domain.normalization;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestionTextQualityTest {

    @Test
    void keepsRealInterviewQuestions() {
        assertTrue(QuestionTextQuality.usable("Что такое HashMap?"));
        assertTrue(QuestionTextQuality.usable("HashMap что такое"));
        assertTrue(QuestionTextQuality.usable("полиморфизм"));
        assertTrue(QuestionTextQuality.usable("инкапсуляция"));
        assertTrue(QuestionTextQuality.usable("HashMap"));
        assertTrue(QuestionTextQuality.usable("SOLID"));
        assertTrue(QuestionTextQuality.usable("Что такое C++?"));
    }

    @Test
    void rejectsKeyboardSmashAndEmptyMarks() {
        assertFalse(QuestionTextQuality.usable("аоашопигпапопг"));
        assertFalse(QuestionTextQuality.usable("asdfghjkl"));
        assertFalse(QuestionTextQuality.usable("qwertyuiop"));
        assertFalse(QuestionTextQuality.usable("???"));
        assertFalse(QuestionTextQuality.usable("1"));
        assertFalse(QuestionTextQuality.usable(" "));
    }
}
