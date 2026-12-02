package com.example.question_service.api.controller;

import com.example.question_service.api.dto.TextCorrectionResponse;
import com.example.question_service.search.TextCorrectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class TextCorrectionControllerImpl implements TextCorrectionController {

    private final TextCorrectionService textCorrectionService;

    @Override
    public TextCorrectionResponse correct(String text) {
        return new TextCorrectionResponse(textCorrectionService.suggest(text));
    }
}
