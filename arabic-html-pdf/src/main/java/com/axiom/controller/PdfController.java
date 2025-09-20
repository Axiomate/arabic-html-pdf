package com.axiom.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.axiom.service.PdfService;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@RestController
@RequestMapping("/generate-pdf")
public class PdfController {
	@Autowired
	PdfService pdfService;

	@PostMapping(value = "/generate", produces = MediaType.APPLICATION_PDF_VALUE)
	public ResponseEntity<byte[]> generatePdf(@RequestParam(required = true) String fileName,@RequestBody List<String> params) {
		return pdfService.generatePdf(fileName,params);
	}

	@GetMapping("/iswarworking")
	public ResponseEntity<String> checkWarWorking() {
		return new ResponseEntity<>("War is working", HttpStatus.OK);
	}

}
