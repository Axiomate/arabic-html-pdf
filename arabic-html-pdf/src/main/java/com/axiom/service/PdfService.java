package com.axiom.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.axiom.config.PropertyConfig;
import com.axiom.utils.PdfUtils;

@Service
public class PdfService {
	@Autowired
	PropertyConfig propertyConfig;
	@Autowired 
	PdfUtils pdfUtils;

	public ResponseEntity<byte[]> generatePdf(String fileName, List<String> params) {
		try {
            String templatePath = propertyConfig.getHtmlTemplatePath() + "/"+fileName+".html";
            String htmlContent = pdfUtils.loadHtmlTemplate(templatePath);
            String formattedHtml = pdfUtils.formatStringMessage(htmlContent, params);
            byte[] pdfBytes = pdfUtils.generatePdfFromHtml(formattedHtml);
			HttpHeaders headers = new HttpHeaders();
			headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=generated.pdf");
			headers.add(HttpHeaders.CONTENT_TYPE, "application/pdf");
			return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
		}
	}	
}
