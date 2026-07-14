package com.lingque.geo.knowledge.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.file.service.FileService;
import com.lingque.geo.knowledge.dto.KnowledgeImportRequest;
import com.lingque.geo.knowledge.dto.KnowledgeImportResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/**
 * 知识库文件导入服务。支持 PDF / Word / TXT / CSV / Markdown 等格式导入为品牌知识项。
 */
@Service
public class KnowledgeImportService {

    private static final long MAX_FILE_SIZE_BYTES = 20L * 1024 * 1024;
    private static final int MAX_CONTENT_LENGTH = 30000;

    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;
    private final FileService fileService;

    public KnowledgeImportService(JdbcTemplate jdbcTemplate, TenantGuard tenantGuard, FileService fileService) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
        this.fileService = fileService;
    }

    public KnowledgeImportResponse importFromFile(MultipartFile file, KnowledgeImportRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();

        if (file == null || file.isEmpty()) {
            throw new BizException("请上传文件");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BizException("文件大小不能超过 20MB");
        }

        // 先复用 FileService 完成文件落盘与记录，便于后续追溯
        var fileResponse = fileService.upload(file);

        String originalName = StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : "uploaded";
        String extension = getFileExtension(originalName).toLowerCase();
        String content;
        try {
            content = extractTextFromFile(file, extension);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException("文件解析失败：" + e.getMessage());
        }

        if (!StringUtils.hasText(content)) {
            throw new BizException("未能从文件中提取到正文内容");
        }

        // 超长内容做截断，避免超出 LLM 上下文与数据库存储压力
        String trimmedContent = content.length() > MAX_CONTENT_LENGTH
                ? content.substring(0, MAX_CONTENT_LENGTH) + "\n\n[内容已截断，原始文件已保存，可下载查看]"
                : content;

        String title = StringUtils.hasText(request.title())
                ? request.title().trim()
                : extractTitle(content, originalName);

        Long itemId = IdWorker.getId();
        jdbcTemplate.update("""
                        INSERT INTO brand_knowledge_item (
                            id, tenant_id, category, title, content,
                            source_type, source_name, source_url, tags, version,
                            confidence_score, status, sort_order, deleted,
                            created_by, created_at, updated_at
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
                        """,
                itemId,
                tenantId,
                request.category(),
                title,
                trimmedContent,
                "file",
                originalName,
                StringUtils.hasText(request.sourceUrl()) ? request.sourceUrl() : fileResponse.fileUrl(),
                request.tags(),
                1,
                85,
                "active",
                0,
                0,
                userId
        );

        return new KnowledgeImportResponse(
                1,
                List.of(itemId),
                "成功导入 1 条知识项，来源文件：" + originalName
        );
    }

    private String extractTextFromFile(MultipartFile file, String extension) throws Exception {
        return switch (extension) {
            case "md", "markdown", "txt", "csv" -> new String(file.getBytes(), StandardCharsets.UTF_8);
            case "docx" -> extractDocxText(file);
            case "doc" -> extractDocText(file);
            case "pdf" -> extractPdfText(file);
            default -> throw new BizException("不支持的文件格式：" + extension + "，当前支持 pdf/doc/docx/txt/md/csv");
        };
    }

    private String extractDocxText(MultipartFile file) throws Exception {
        try (XWPFDocument document = new XWPFDocument(file.getInputStream())) {
            XWPFWordExtractor extractor = new XWPFWordExtractor(document);
            return extractor.getText();
        }
    }

    private String extractDocText(MultipartFile file) throws Exception {
        try (HWPFDocument document = new HWPFDocument(file.getInputStream())) {
            WordExtractor extractor = new WordExtractor(document);
            return extractor.getText();
        }
    }

    private String extractPdfText(MultipartFile file) throws Exception {
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    private String getFileExtension(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "";
        }
        int lastDot = filename.lastIndexOf('.');
        return lastDot > 0 && lastDot < filename.length() - 1
                ? filename.substring(lastDot + 1)
                : "";
    }

    private String extractTitle(String content, String fallbackName) {
        String text = content.trim();
        if (text.startsWith("# ")) {
            int end = text.indexOf('\n');
            if (end > 2) {
                return text.substring(2, end).trim();
            }
        }
        String[] lines = text.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (StringUtils.hasText(trimmed) && trimmed.length() <= 200) {
                return trimmed;
            }
        }
        String base = fallbackName.lastIndexOf('.') > 0
                ? fallbackName.substring(0, fallbackName.lastIndexOf('.'))
                : fallbackName;
        return base;
    }
}
