package org.openmrs.module.idgen.validator;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * Quick test to verify the new batch-bundle-page format
 */
public class Mod223FormatTest {
	
	Mod223IdentifierValidator validator;
	
	@Before
	public void beforeEachTest() {
		validator = new Mod223IdentifierValidator();
	}
	
	/**
	 * Test case: SF/0-154-3-AX/ format
	 * Bundle (book) = 154, Page (record) = 3, Progtool = 3 (SF prefix)
	 */
	@Test
	public void shouldGenerateCheckDigits() throws Exception {
		String base = "SF/0-154-3-";
		String fullIdentifier = validator.getValidIdentifier(base);
		System.out.println("SF/0-154-3- generates: " + fullIdentifier);
		Assert.assertTrue(fullIdentifier.startsWith("SF/0-154-3-"));
		Assert.assertTrue(validator.isValid(fullIdentifier));
		Assert.assertTrue(validator.isValid(fullIdentifier + "/"));
	}
	
	/**
	 * Test case: NO prefix (should use default progtool=3)
	 * Format: batch-bundle-page-check
	 */
	@Test
	public void shouldAcceptFormatWithoutPrefix() throws Exception {
		String base = "0-154-3-";
		String fullIdentifier = validator.getValidIdentifier(base);
		System.out.println("Without prefix: " + base + " generates: " + fullIdentifier);
		Assert.assertTrue("Should validate identifier without prefix", validator.isValid(fullIdentifier));
		Assert.assertFalse("Should not have prefix", fullIdentifier.startsWith("SF/") || fullIdentifier.startsWith("SFP/"));
	}
	
	/**
	 * Test validation of SF/0-154-3-AX/
	 */
	@Test
	public void shouldValidateFormatWithTrailingSlash() throws Exception {
		String identifier = "SF/0-154-3-AX/";
		Assert.assertTrue("Should validate SF/0-154-3-AX/", validator.isValid(identifier));
	}

    /**
     * Test case: Zero at begining of page and book numbers
     */
    @Test
    public void shouldValidateZeroValues() throws Exception {
        String base = "1-12-001-";
        String identifier = validator.getValidIdentifier(base);
        System.out.println("Zero values: " + base + " generates: " + identifier);
        Assert.assertTrue("Should validate identifier with zero values", validator.isValid(identifier));
    }
    
	
	/**
	 * Test various book and page numbers with and without prefixes
	 */
	@Test
	public void shouldHandleVariousBookAndPageNumbers() throws Exception {
		String[] testCases = {
			"SF/0-100-1-",
			"SF/0-200-10-",
			"SF/1-300-100-",
			"SFP/2-75-25-",
			// Without prefixes
			"0-100-1-",
			"0-200-10-",
			"1-300-100-",
			"0-50-5-",
			"2-75-25-"
		};
		
		for (String base : testCases) {
			String full = validator.getValidIdentifier(base);
			System.out.println(base + " -> " + full);
			Assert.assertTrue("Should validate generated identifier: " + full, 
				validator.isValid(full));
		}
	}
}
