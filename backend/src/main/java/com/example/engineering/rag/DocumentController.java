package com.example.engineering.rag;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;

import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.xml.sax.ContentHandler;
import org.apache.tika.parser.ParseContext;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {
    private final VectorStore vectors;
    private final JdbcTemplate db;

    public DocumentController(VectorStore vectors, JdbcTemplate db) {
        this.vectors = vectors;
        this.db = db;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> upload(@RequestPart("file") @NotNull MultipartFile file, @AuthenticationPrincipal Jwt actor) throws Exception {
        if (file.isEmpty() || file.getSize() > 10 * 1024 * 1024)
            throw new IllegalArgumentException("File must be between 1 byte and 10 MB");
        var name = Objects.requireNonNullElse(file.getOriginalFilename(), "upload");
        var ext = name.toLowerCase(Locale.ROOT);
        if (!(ext.endsWith(".pdf") || ext.endsWith(".docx") || ext.endsWith(".txt")))
            throw new IllegalArgumentException("Only PDF, DOCX and TXT files are accepted");
        var parser = new AutoDetectParser();
        var handler = new BodyContentHandler(2_000_000);
        var metadata = new Metadata();
        try (InputStream in = file.getInputStream()) {
            parser.parse(in, handler, metadata, new ParseContext());
        }
        String text = handler.toString().replaceAll("\\s+", " ").trim();
        if (text.isBlank()) throw new IllegalArgumentException("No readable text found in document");
        String checksum = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(file.getBytes()));
        UUID documentId = UUID.randomUUID();
        db.update("INSERT INTO documents(id,filename,content_type,checksum,uploaded_by) VALUES (?,?,?,?,?) ON CONFLICT(checksum) DO NOTHING", documentId, name, Objects.requireNonNullElse(file.getContentType(), "application/octet-stream"), checksum, actor.getClaimAsString("email"));
        var actual = db.queryForObject("SELECT id FROM documents WHERE checksum=?", (rs, n) -> rs.getObject(1, UUID.class), checksum);
        List<Document> chunks = new ArrayList<>();
        int size = 1000, overlap = 150;
        for (int start = 0, index = 0; start < text.length(); start += size - overlap, index++) {
            String part = text.substring(start, Math.min(start + size, text.length()));
            if (part.isBlank()) continue;
            chunks.add(new Document(part, Map.of("documentId", actual.toString(), "filename", name, "chunkIndex", index)));
        }
        vectors.add(chunks);
        return Map.of("documentId", actual, "filename", name, "chunks", chunks.size());
    }
}
