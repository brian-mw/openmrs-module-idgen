package org.openmrs.module.idgen.validator;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

public class Mod223IdentifierValidatorTest {
	
	Mod223IdentifierValidator validator;
	
	@Before
	public void beforeEachTest() {
		validator = new Mod223IdentifierValidator();
	}
	
	/**
	 * Test case: Hyphenated format without prefix (uses any matching progtool)
	 */
	@Test
	public void mod223_shouldValidateHyphenatedIdentifier() throws Exception {
		String identifier = "0-154-3-AX";
		Assert.assertTrue(validator.isValid(identifier));
	}
	
	/**
	 * Test case: SF/ prefix should use progtool 3
	 */
	@Test
	public void mod223_shouldValidatePrefix() throws Exception {
		String base = "SF/2-264-68-";
		String fullIdentifier = validator.getValidIdentifier(base);
		Assert.assertTrue(validator.isValid(fullIdentifier));
		Assert.assertTrue(fullIdentifier.startsWith("SF/"));
	}
	
	/**
	 * Test case: Formatted identifier with trailing slash
	 */
	@Test
	public void mod223_shouldValidateFormattedIdentifierWithTrailingSlash() throws Exception {
		String base = "SF/2-264-68-";
		String identifier = validator.getValidIdentifier(base);
		// Validator should handle trailing slash
		Assert.assertTrue(validator.isValid(identifier + "/"));
	}
	
	/**
	 * Test case: Zero values with check digits
	 */
	@Test
	public void mod223_shouldValidateZeroValues() throws Exception {
		String base = "0-0-0-";
		String identifier = validator.getValidIdentifier(base);
		Assert.assertTrue(validator.isValid(identifier));
	}
	
	/**
	 * Test case: empty/null should be valid
	 */
	@Test
	public void mod223_shouldValidateEmpty() throws Exception {
		Assert.assertTrue(validator.isValid(null));
		Assert.assertTrue(validator.isValid(""));
		Assert.assertTrue(validator.isValid("   "));
	}
	
	/**
	 * Test case: identifier without check digits should fail
	 */
	@Test
	public void mod223_shouldRejectIdentifierWithoutCheckDigits() throws Exception {
		String identifier = "0-154-3-";
		Assert.assertFalse(validator.isValid(identifier));
	}
	
	/**
	 * Test case: identifier with invalid check characters (not in alphabet)
	 */
	@Test
	public void mod223_shouldRejectInvalidCheckCharacters() throws Exception {
		String identifier = "0-154-3-XX"; // X is not in ALPHABET
		Assert.assertFalse(validator.isValid(identifier));
	}
	
	/**
	 * Test case: identifier with wrong check digits
	 */
	@Test
	public void mod223_shouldRejectWrongCheckDigits() throws Exception {
		String identifier = "0-154-3-ER"; // Wrong check digits
		Assert.assertFalse(validator.isValid(identifier));
	}
	
	/**
	 * Test generating check characters for small numbers
	 */
	@Test
	public void mod223_shouldGenerateCheckCharactersForSmallNumbers() throws Exception {
		String base = "0-1-1-";
		String fullIdentifier = validator.getValidIdentifier(base);
		Assert.assertTrue(validator.isValid(fullIdentifier));
		// Should have exactly 2 check characters appended
		Assert.assertEquals(base.length() + 2, fullIdentifier.length());
	}
	
	/**
	 * Test generating check characters for large numbers
	 */
	@Test
	public void mod223_shouldGenerateCheckCharactersForLargeNumbers() throws Exception {
		String base = "5-999-999-";
		String fullIdentifier = validator.getValidIdentifier(base);
		Assert.assertTrue(validator.isValid(fullIdentifier));
		Assert.assertEquals(base.length() + 2, fullIdentifier.length());
	}
	
	/**
	 * Test that generated identifiers are always valid
	 */
	@Test
	public void mod223_shouldAlwaysGenerateValidIdentifiers() throws Exception {
		String[] testBases = {
			"0-1-1-", 
			"0-10-10-", 
			"0-100-100-", 
			"1-200-50-", 
			"2-300-75-", 
			"5-999-999-"
		};
		
		for (String base : testBases) {
			String fullIdentifier = validator.getValidIdentifier(base);
			Assert.assertTrue("Generated identifier should be valid: " + fullIdentifier, 
					validator.isValid(fullIdentifier));
		}
	}
	
	/**
	 * Test that generated identifiers with prefixes are valid
	 */
	@Test
	public void mod223_shouldGenerateValidIdentifiersWithPrefixes() throws Exception {
		String[] testBases = {
			"SF/1-200-3-", 
			"SFP/2-150-10-"
		};
		
		for (String base : testBases) {
			String fullIdentifier = validator.getValidIdentifier(base);
			Assert.assertTrue("Generated identifier with prefix should be valid: " + fullIdentifier, 
					validator.isValid(fullIdentifier));
		}
	}
	
	@Test
	public void mod223_shouldValidateKnownSftIdentifiers() throws Exception {
		String[] knownValidSftIdentifiers = {
			"SFT/0-0-98-LS/",
			"SFT/0-0-158-RK/",
			"SFT/0-0-61-SM/",
			"SFT/0-0-34-MM/",
			"SFT/0-0-83-DA/",
			"SFT/0-0-193-TD/",
			"SFT/0-0-125-DK/",
			"SFT/0-0-39-XM/",
			"SFT/0-0-16-LG/",
			"SFT/0-0-109-ED/"
		};
		
		for (String identifier : knownValidSftIdentifiers) {
			Assert.assertTrue("Should validate known SFT identifier: " + identifier,
					validator.isValid(identifier));
		}
	}
	
	@Test
	public void mod223_shouldGenerateCorrectSftCheckCharacters() throws Exception {
		Assert.assertEquals("SFT/0-0-98-LS", validator.getValidIdentifier("SFT/0-0-98-"));
		Assert.assertEquals("SFT/0-0-158-RK", validator.getValidIdentifier("SFT/0-0-158-"));
		Assert.assertEquals("SFT/0-0-39-XM", validator.getValidIdentifier("SFT/0-0-39-"));
		Assert.assertEquals("SFT/0-0-98-LS", validator.getValidIdentifier("SFT/0-0-98-"));
		Assert.assertEquals("SFT/0-0-158-RK", validator.getValidIdentifier("SFT/0-0-158-"));
		Assert.assertEquals("SFT/0-0-39-XM", validator.getValidIdentifier("SFT/0-0-39-"));
	}
	

	/**
	 * Test that still validates sft without prefix
	 * 
	 */
	@Test
	public void mod223_shouldValidateSftWithoutPrefix() throws Exception {
		String base = "0-0-98-";
		String fullIdentifier = validator.getValidIdentifier(base);
		System.out.println("Without prefix: " + base + " generates: " + fullIdentifier);
		Assert.assertEquals("0-0-98-LS", fullIdentifier);
		Assert.assertTrue(validator.isValid(fullIdentifier));
	}

	/**
	 * Test case: SFT with wrong check digits should fail
	 */
	@Test
	public void mod223_shouldRejectWrongSftCheckDigits() throws Exception {
		Assert.assertFalse(validator.isValid("SFT/0-0-98-RK/"));
		Assert.assertFalse(validator.isValid("SFT/0-0-158-LS/"));
	}
	
	/**
	 * Test case: SF identifiers should still validate after SFT changes (regression)
	 */
	@Test
	public void mod223_shouldStillValidateSfIdentifiersAfterSftChange() throws Exception {
		Assert.assertTrue(validator.isValid("SF/0-154-3-AX/"));
		Assert.assertTrue(validator.isValid("0-154-3-AX"));
		
		String sfGenerated = validator.getValidIdentifier("SF/2-264-68-");
		Assert.assertTrue(validator.isValid(sfGenerated));
	}
	
	/**
	 * Test getName returns correct name
	 */
	@Test
	public void mod223_shouldReturnCorrectName() throws Exception {
		Assert.assertEquals("Mod-223 Check Digit Validator (2 characters)", validator.getName());
	}
	
	/**
	 * Test getAllowedCharacters includes digits and alphabet
	 */
	@Test
	public void mod223_shouldReturnAllo1wedCharacters() throws Exception {
		String allowed = validator.getAllowedCharacters();
		Assert.assertTrue(allowed.contains("0123456789"));
		Assert.assertTrue(allowed.contains("A"));
		Assert.assertTrue(allowed.contains("Z"));
	}
}
