package com.springai.demo.model;

import java.util.List;

public record IngestResult(int documentIndexed, List<String> titles) {
}
