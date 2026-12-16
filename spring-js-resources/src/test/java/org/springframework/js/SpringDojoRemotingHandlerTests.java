/*
 * Copyright 2004-2026 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.js;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class SpringDojoRemotingHandlerTests {

	private static final String BODY = "<b>Error</b> details";

	private ScriptEngine engine;

	@Before
	public void setUp() throws Exception {
		this.engine = new ScriptEngineManager().getEngineByName("nashorn");
		this.engine.eval("var console = { error: function() {} };"
				+ "var document = { createElement: function(tag) { return { tagName: tag, textContent: null }; } };"
				+ "var dialogContent;"
				+ "var dijit = { Dialog: function() { this.domNode = { style: {} };"
				+ "  this.setContent = function(content) { dialogContent = content; }; this.show = function() {}; } };"
				// Nashorn implements ECMAScript 5.1, which has no String.prototype.includes.
				+ "if (!String.prototype.includes) { String.prototype.includes = function(s) { return this.indexOf(s) !== -1; }; }");
		eval("META-INF/web-resources/spring/Spring.js");
		this.engine.eval("var dojo = { require: function() {}, connect: function() {}, addOnLoad: function() {},"
				+ "  declare: function(name, base, props) { Spring[name.substring('Spring.'.length)] = props; } };");
		eval("META-INF/web-resources/spring/Spring-Dojo.js");
	}

	@Test
	public void nonHtmlErrorResponseIsShownAsText() throws Exception {
		handleError("text/plain;charset=UTF-8");
		assertEquals("object", this.engine.eval("typeof dialogContent"));
		assertEquals(BODY, this.engine.eval("dialogContent.textContent"));
	}

	@Test
	public void htmlErrorResponseIsShownAsMarkup() throws Exception {
		handleError("text/html;charset=UTF-8");
		assertEquals("string", this.engine.eval("typeof dialogContent"));
		assertEquals(BODY, this.engine.eval("dialogContent"));
	}

	private void handleError(String contentType) throws Exception {
		this.engine.put("contentType", contentType);
		this.engine.put("body", BODY);
		this.engine.eval("Spring.debug = true;"
				+ "Spring.RemotingHandler.handleError({}, { xhr: { status: 500, responseText: body,"
				+ "  getResponseHeader: function(name) { return name === 'Content-Type' ? contentType : null; } } });");
	}

	private void eval(String resource) throws Exception {
		try (Reader reader = new InputStreamReader(
				getClass().getClassLoader().getResourceAsStream(resource), StandardCharsets.UTF_8)) {
			this.engine.eval(reader);
		}
	}

}
