package com.axiom.utils;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import com.itextpdf.html2pdf.HtmlConverter;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.font.TextAttribute;
import java.awt.image.BufferedImage;
import java.text.AttributedString;
import java.util.Base64;
import java.util.HashMap;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

@Component
public class PdfUtils {
	private static String FONT_ARABIC = "fonts/NotoSansArabic-Regular.ttf";

	public String formatStringMessage(String message, List<String> paramsList) {
		try {
			if (paramsList == null || paramsList.isEmpty())
				return message;
			for (int i = 0; i < paramsList.size(); i++) {
				message = message.replace("{" + i + "}",
						ObjectUtils.isNotEmpty(paramsList.get(i)) ? paramsList.get(i).toString() : "");
			}
			return message;
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
	}

	public String loadHtmlTemplate(String filePath) {
		StringBuilder content = new StringBuilder();
		try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
			String line;
			while ((line = br.readLine()) != null) {
				content.append(line).append("\n"); // Preserve formatting
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		return content.toString();
	}

	public String getImagePath(String basePath, String fileName) {
		if (fileName == null || fileName.isEmpty())
			return "";
		String fullPath = "file:///" + basePath + fileName;
		fullPath = fullPath.replace("\\", "/");
		if (!Files.exists(Paths.get(basePath + fileName))) {
			System.err.println("Image NOT found: " + fullPath);
			return "";
		}
		return fullPath;
	}

	public String getImagePath(String filePath) {
		if (filePath == null || filePath.isEmpty())
			return "";
		String fullPath = "file:///" + filePath;
		fullPath = fullPath.replace("\\", "/");
		if (!Files.exists(Paths.get(filePath))) {
			System.err.println("Image NOT found: " + fullPath);
			return "";
		}
		return fullPath;
	}

	public byte[] generatePdfFromHtml(String htmlContent) {
		try (ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
			htmlContent = processHtmlWithEmbeddedImages(htmlContent);
			PdfWriter writer = new PdfWriter(bos);
			PdfDocument pdfDocument = new PdfDocument(writer);
			ByteArrayInputStream htmlStream = new ByteArrayInputStream(htmlContent.getBytes());
			HtmlConverter.convertToPdf(htmlStream, pdfDocument);
			return bos.toByteArray();
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
	}

	private String processHtmlWithEmbeddedImages(String htmlContent) throws IOException {
		Document document = Jsoup.parse(htmlContent);
		Elements arabicSpans = document.select("span.arabic");

		for (Element span : arabicSpans) {
			String rawHtml = span.html(); // to preserve line breaks like <br>
			String text = rawHtml.replace("<br>", "\n").replace("{{BR}}", "\n");
			String styleAttr = span.hasAttr("style") ? span.attr("style") : "";
			String base64Image = generateArabicImageAsBase64(text, styleAttr);

			Element img = document.createElement("img");
			img.attr("src", "data:image/png;base64," + base64Image);
			img.attr("alt", "arabic");
			if (!styleAttr.isEmpty()) {
				img.attr("style", styleAttr);
			}
			span.replaceWith(img);
		}
		return document.html();
	}

	private String generateArabicImageAsBase64(String text, String styleAttr) throws IOException {
		// Default styles
		float fontSize = 28f;
		int fontStyle = Font.PLAIN;
		Color textColor = Color.BLACK;
		Color backgroundColor = new Color(255, 255, 255, 0); // transparent
		boolean underline = false;

		// Parse inline styles
		Map<String, String> styles = parseInlineStyle(styleAttr);
		if (styles.containsKey("font-size")) {
			String size = styles.get("font-size").replaceAll("[^\\d.]", "");
			fontSize = Float.parseFloat(size);
		}
		if ("bold".equalsIgnoreCase(styles.get("font-weight"))) {
			fontStyle |= Font.BOLD;
		}
		if ("italic".equalsIgnoreCase(styles.get("font-style"))) {
			fontStyle |= Font.ITALIC;
		}
		if ("underline".equalsIgnoreCase(styles.get("text-decoration"))) {
			underline = true;
		}
		if (styles.containsKey("color")) {
			try {
				textColor = parseColor(styles.get("color"));
			} catch (Exception ignored) {
			}
		}
		if (styles.containsKey("background")) {
			try {
				backgroundColor = parseColor(styles.get("background"));
			} catch (Exception ignored) {
			}
		}

		// Load Arabic font
		Font arabicFont;
		try (InputStream fontStream = getClass().getClassLoader().getResourceAsStream(FONT_ARABIC)) {
			if (fontStream == null) {
				throw new IOException("Arabic font not found in classpath: " + FONT_ARABIC);
			}
			arabicFont = Font.createFont(Font.TRUETYPE_FONT, fontStream).deriveFont(fontStyle, fontSize);
		} catch (FontFormatException e) {
			throw new IOException("Invalid Arabic font format", e);
		}

		// Prepare lines and measure
		String[] lines = text.split("\n");
		BufferedImage tempImg = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = tempImg.createGraphics();
		g.setFont(arabicFont);
		FontMetrics metrics = g.getFontMetrics();
		int lineHeight = metrics.getHeight();
		int maxWidth = 0;
		for (String line : lines) {
			int lineWidth = metrics.stringWidth(line);
			if (lineWidth > maxWidth) maxWidth = lineWidth;
		}
		g.dispose();

		int padding = 3;
		int width = maxWidth + padding * 2;
		int height = lineHeight * lines.length + padding * 2;

		// Create image and draw text
		BufferedImage finalImg = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = finalImg.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

		// Fill background
		graphics.setColor(backgroundColor);
		graphics.fillRect(0, 0, width, height);

		// Draw each line
		graphics.setColor(textColor);
		graphics.setFont(arabicFont);
		int y = padding + metrics.getAscent();
		for (String line : lines) {
			if (line != null && !line.isEmpty()) {

				AttributedString attrStr = new AttributedString(line);
				attrStr.addAttribute(TextAttribute.FONT, arabicFont);
				attrStr.addAttribute(TextAttribute.RUN_DIRECTION, TextAttribute.RUN_DIRECTION_RTL);
				if (underline) {
					attrStr.addAttribute(TextAttribute.UNDERLINE, TextAttribute.UNDERLINE_ON);
				}
				int lineWidth = metrics.stringWidth(line);
				int x = width - padding - lineWidth;
				graphics.drawString(attrStr.getIterator(), x, y);
				y += lineHeight;
			}
		}
		graphics.dispose();

		// Encode image
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		ImageIO.write(finalImg, "png", baos);
		return Base64.getEncoder().encodeToString(baos.toByteArray());
	}

	private Color parseColor(String cssColor) {
		cssColor = cssColor.trim().toLowerCase();
		if (cssColor.startsWith("#")) {
			return Color.decode(cssColor);
		}
		switch (cssColor) {
			case "black":
				return Color.BLACK;
			case "white":
				return Color.WHITE;
			case "red":
				return Color.RED;
			case "blue":
				return Color.BLUE;
			case "green":
				return Color.GREEN;
			case "gray":
				return Color.GRAY;
			default:
				return Color.BLACK;
		}
	}

	private Map<String, String> parseInlineStyle(String style) {
		Map<String, String> styles = new HashMap<>();
		if (style == null || StringUtils.isBlank(style)) return styles;
		String[] declarations = style.split(";");
		for (String declaration : declarations) {
			String[] pair = declaration.split(":", 2);
			if (pair.length == 2) {
				String property = pair[0].trim().toLowerCase();
				String value = pair[1].trim();
				if (!property.isEmpty() && !value.isEmpty()) {
					styles.put(property, value);
				}
			}
		}
		return styles;
	}
}
