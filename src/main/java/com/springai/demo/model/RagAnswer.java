package com.springai.demo.model;

import java.util.List;

public record RagAnswer(String question, String answer, List<Citation> citations) {
}
