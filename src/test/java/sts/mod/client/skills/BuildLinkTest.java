package sts.mod.client.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import org.junit.jupiter.api.Test;

class BuildLinkTest {
	@Test
	void parsesBareBuildId() throws Exception {
		assertEquals("AbC123xy", BuildLink.parseBuildId("AbC123xy"));
		assertEquals("AbC123xy", BuildLink.parseBuildId("  AbC123xy  "));
	}

	@Test
	void parsesStsBuildLinks() throws Exception {
		assertEquals("AbC123xy", BuildLink.parseBuildId("https://sts.deepa.cat/b/AbC123xy"));
		assertEquals("AbC123xy", BuildLink.parseBuildId("https://www.sts.deepa.cat/b/AbC123xy/"));
		assertEquals("AbC123xy", BuildLink.parseBuildId("https://dev.deepa.cat/b/v8/AbC123xy?x=1"));
		assertEquals("AbC123xy", BuildLink.parseBuildId("http://localhost:3001/b/AbC123xy"));
	}

	@Test
	void rejectsRawTokensAndNonStsLinks() {
		assertThrows(IOException.class, () -> BuildLink.parseBuildId("v1_AbCdEfGhIjKlMnOpQrStUvWxYz"));
		assertThrows(
			IOException.class,
			() -> BuildLink.parseBuildId("https://sts.deepa.cat/builder/?cl=Cleric&sk=DivineJustice:2")
		);
		assertThrows(IOException.class, () -> BuildLink.parseBuildId("https://example.com/b/AbC123xy"));
		assertThrows(IOException.class, () -> BuildLink.parseBuildId("https://sts.deepa.cat/builder/AbC123xy"));
	}
}
