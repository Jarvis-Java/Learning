package com.amit.aiassistant.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TextChunkerTest {
    private final TextChunker chunker=new TextChunker();
    @Test void emptyTextReturnsNoChunks(){assertTrue(chunker.chunk(" ",500,50).isEmpty());}
    @Test void splitsLongTextAndPreservesContent(){
        String text="Spring AI makes it easier to connect enterprise data with language models. ".repeat(30);
        var chunks=chunker.chunk(text,300,40);
        assertTrue(chunks.size()>1); assertTrue(chunks.stream().allMatch(s->!s.isBlank()));
        assertTrue(String.join(" ",chunks).contains("Spring AI"));
    }
    @Test void rejectsInvalidOverlap(){assertThrows(IllegalArgumentException.class,()->chunker.chunk("hello",100,100));}
}
