package com.axiom.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "property.config")
public class PropertyConfig {
	@Value("${property.config.attachmentpath}")
	private String attachmentpath;
	@Value("${property.config.html.template.path}")
	private String htmlTemplatePath;

	public String getAttachmentpath() {
		return attachmentpath;
	}

	public void setAttachmentpath(String attachmentpath) {
		this.attachmentpath = attachmentpath;
	}

	public String getHtmlTemplatePath() {
		return htmlTemplatePath;
	}

	public void setHtmlTemplatePath(String htmlTemplatePath) {
		this.htmlTemplatePath = htmlTemplatePath;
	}
}
