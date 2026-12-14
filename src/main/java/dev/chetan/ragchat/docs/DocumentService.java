package dev.chetan.ragchat.docs;

import jakarta.annotation.PostConstruct;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Ingestion: file → text (per page) → chunks → retriever index. */
@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);

    private final Retriever retriever;
    private final Chunker chunker = new Chunker(900, 150);
    private final Map<String, Integer> documents = new TreeMap<>(); // name -> chunk count

    public DocumentService(Retriever retriever) {
        this.retriever = retriever;
    }

    /** Loads the sample runbooks so the app is useful straight away. */
    @PostConstruct
    void loadSamples() throws IOException {
        Resource[] samples = new PathMatchingResourcePatternResolver().getResources("classpath:sample-docs/*.md");
        for (Resource r : samples) {
            ingest(r.getFilename(), r.getContentAsByteArray());
        }
        log.info("Loaded {} sample documents", samples.length);
    }

    public synchronized int ingest(String fileName, byte[] bytes) throws IOException {
        if (documents.containsKey(fileName)) {
            throw new IllegalArgumentException("A document named " + fileName + " is already loaded.");
        }
        List<Chunk> chunks = new ArrayList<>();
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".pdf")) {
            try (PDDocument pdf = Loader.loadPDF(bytes)) {
                PDFTextStripper stripper = new PDFTextStripper();
                for (int page = 1; page <= pdf.getNumberOfPages(); page++) {
                    stripper.setStartPage(page);
                    stripper.setEndPage(page);
                    chunks.addAll(chunker.chunk(fileName, page, stripper.getText(pdf)));
                }
            }
        } else if (lower.endsWith(".md") || lower.endsWith(".txt")) {
            chunks.addAll(chunker.chunk(fileName, 1, new String(bytes, StandardCharsets.UTF_8)));
        } else {
            throw new IllegalArgumentException("Supported files: .pdf, .md, .txt");
        }
        if (chunks.isEmpty()) {
            throw new IllegalArgumentException("No text found in " + fileName + " (scanned PDFs need OCR first).");
        }
        retriever.add(chunks);
        documents.put(fileName, chunks.size());
        return chunks.size();
    }

    public synchronized Map<String, Integer> list() {
        return Map.copyOf(documents);
    }

    public synchronized void clear() {
        retriever.clear();
        documents.clear();
    }
}
