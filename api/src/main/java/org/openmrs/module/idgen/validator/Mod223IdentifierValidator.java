/**
 * The contents of this file are subject to the OpenMRS Public License
 * Version 1.0 (the "License"); you may not use this file except in
 * compliance with the License. You may obtain a copy of the License at
 * http://license.openmrs.org
 *
 * Software distributed under the License is distributed on an "AS IS"
 * basis, WITHOUT WARRANTY OF ANY KIND, either express or implied. See the
 * License for the specific language governing rights and limitations
 * under the License.
 *
 * Copyright (C) OpenMRS, LLC.  All Rights Reserved.
 */
package org.openmrs.module.idgen.validator;

import org.openmrs.patient.IdentifierValidator;
import org.openmrs.patient.UnallowedIdentifierException;

import java.util.HashMap;
import java.util.Map;

/**
 * A IdentifierValidator based on the Mod 223 Algorithm.
 * This algorithm generates two check characters from a numeric identifier using modulo 223 
 * arithmetic combined with a base-15 alphabet encoding.
 * 
 * Format: [prefix/]batch-bundle-page-check[/]
 * - prefix: optional program prefix (SF/, SFP/, ART)
 * - batch: batch number (concatenated with book number in filing index)
 * - bundle: bundle number = book number
 * - page: page number = record number
 * - check: two check characters
 * 
 * The hyphenated format (batch-bundle-page-check) is REQUIRED.
 * The prefix is optional; without a prefix, the validator will check against all progtool codes.
 * 
 * Examples:
 * - SF/0-154-3-AX/ (with SF/ prefix)
 * - 0-154-3-AX (without prefix)
 * - SFP/1-200-5-RU/ (with SFP/ prefix)
 * - SFT/2-100-10-XX (with SFT prefix, no trailing slash)
 * 
 * The alphabet uses 15 characters: ADEGHJKLMRSTUXZ
 */
public class Mod223IdentifierValidator implements IdentifierValidator {
	
	private static final String ALPHABET = "ADEGHJKLMRSTUXZ";
	private static final int BASE = 15;
	private static final int MODULO = 223;
	private static final int[] VALID_PROGTOOL_CODES = {3, 4, 7};
	private static final int SFT_PROGTOOL_CODE = 7;
	private static final int RECORD_NUMBER_WIDTH = 3;
	private static final int CHECK_DIGIT_LENGTH = 2;
	private static final int EXPECTED_PARTS_COUNT = 3;
	
	// Map of identifier prefixes to their corresponding progtool codes
	private static final Map<String, Integer> PREFIX_TO_PROGTOOL = new HashMap<>();
	static {
		PREFIX_TO_PROGTOOL.put("SFT/", 7);
		PREFIX_TO_PROGTOOL.put("SF/", 3);
		PREFIX_TO_PROGTOOL.put("SFP/", 4);
	}
	
	/**
	 * @see IdentifierValidator#getName()
	 */
	public String getName() {
		return "Mod-223 Check Digit Validator (2 characters)";
	}
	
	/**
	 * @see IdentifierValidator#getAllowedCharacters()
	 */
	public String getAllowedCharacters() {
		// Base identifier can be numeric, check characters use the alphabet
		return "0123456789" + ALPHABET.toLowerCase() + ALPHABET;
	}
	
	/**
	 * @see IdentifierValidator#getValidIdentifier(String)
	 */
	public String getValidIdentifier(String undecoratedIdentifier) throws UnallowedIdentifierException {
		try {
			// Parse identifier components from format: prefix/batch-bundle-page-
			IdentifierComponents components = parseIdentifier(undecoratedIdentifier);
			
			// If no prefix detected, use sft progtool code for generation
			int progtoolCode = components.progtoolCode != null ? components.progtoolCode : SFT_PROGTOOL_CODE;
			
			// Generate check characters
			String checkChars;
			if (progtoolCode == SFT_PROGTOOL_CODE) {
				checkChars = generateSftCheckCharacters(components.batchNumber, components.bookNumber, components.recordNumber);
			} else {
				checkChars = generateCheckCharacters(
					components.batchNumber,
					components.bookNumber, 
					components.recordNumber, 
					progtoolCode
				);
			}
			
			return undecoratedIdentifier + checkChars;
		} catch (Exception e) {
			throw new UnallowedIdentifierException("Invalid identifier format: " + undecoratedIdentifier, e);
		}
	}
	
	private IdentifierComponents parseIdentifier(String identifier) {
		String upper = identifier.toUpperCase().trim();
		
		// Determine progtool code from prefix
		Integer progtoolCode = null;  // null means no prefix detected
		String prefix = "";
		
		for (Map.Entry<String, Integer> entry : PREFIX_TO_PROGTOOL.entrySet()) {
			if (upper.startsWith(entry.getKey())) {
				progtoolCode = entry.getValue();
				prefix = entry.getKey();
				break;
			}
		}
		
		// Remove prefix if present
		String withoutPrefix = upper.substring(prefix.length());
		
		// Remove trailing slashes and check digits (last 2 alphabet chars before optional trailing slash)
		withoutPrefix = withoutPrefix.replaceAll("/$", "");
		withoutPrefix = withoutPrefix.replaceAll("[A-Z]{2}$", "");
		withoutPrefix = withoutPrefix.replaceAll("-$", ""); // Remove trailing hyphen
		
		// Split by hyphens: batch-bundle-page
		String[] parts = withoutPrefix.split("-");

		if (parts.length != EXPECTED_PARTS_COUNT) {
			throw new IllegalArgumentException(
				"Invalid format. Expected: [prefix/]batch-bundle-page- with exactly " + EXPECTED_PARTS_COUNT + " hyphen-separated parts. " +
				"Examples: SF/0-154-3- or 0-154-3-"
			);
		}
		
		// Parse components
		// parts[0] = batch number
		// parts[1] = bundle = book number
		// parts[2] = page = record number
		
		long batchNumber = Long.parseLong(parts[0]);
		long bookNumber = Long.parseLong(parts[1]);
		long recordNumber = Long.parseLong(parts[2]);
		
		return new IdentifierComponents(batchNumber, bookNumber, recordNumber, progtoolCode);
	}
	
	/**
	 * @see IdentifierValidator#isValid(String)
	 */
	public boolean isValid(String identifier) throws UnallowedIdentifierException {
		if (identifier == null || identifier.trim().isEmpty()) {
			return true; // Null/empty is considered valid
		}
		
		identifier = identifier.trim().toUpperCase();
		
		try {
			// Extract and validate check digits
			String checkDigits = extractCheckDigits(identifier);
			if (checkDigits == null || !isValidCheckDigitFormat(checkDigits)) {
				return false;
			}
			
			// Remove check digits and parse the base identifier
			String identifierWithoutCheck = removeCheckDigits(identifier, checkDigits);
			IdentifierComponents components = parseIdentifier(identifierWithoutCheck);
			
			// Validate against appropriate progtool code(s)
			return validateCheckDigits(components, checkDigits);
			
		} catch (Exception e) {
			// If parsing fails, identifier is invalid
			return false;
		}
	}
	
	/**
	 * @param batchNumber the batch number
	 * @param bookNumber the bundle/book number
	 * @param recordNumber the page/record number
	 * @param progtoolCode the progtool code to use in the calculation
	 * @return two check characters from the alphabet
	 */
	private String generateCheckCharacters(long batchNumber, long bookNumber, long recordNumber, int progtoolCode) {
		// Pad record number to the specified width and reverse it
		String recordNumberPadded = String.format("%0" + RECORD_NUMBER_WIDTH + "d", recordNumber);
		String reversedRecord = new StringBuilder(recordNumberPadded).reverse().toString();
		
		// Build filing index: batch + book_number + reversed_record_number
		String filingIndexString = String.valueOf(batchNumber) + bookNumber + reversedRecord;
		long filingIndex = Long.parseLong(filingIndexString);
		
		// Calculate check number using Mod 223 formula
		long checkNumber = (-(filingIndex + progtoolCode)) % MODULO;
		
		// Handle negative modulo result
		if (checkNumber < 0) {
			checkNumber += MODULO;
		}
		
		// Convert to base-15 representation (2 characters)
		char firstChar = ALPHABET.charAt((int) (checkNumber / BASE));
		char secondChar = ALPHABET.charAt((int) (checkNumber % BASE));
		
		return String.valueOf(firstChar) + secondChar;
	}
	
	/**
	 * Generates check characters for SFT identifiers (progtool code 7).
	 * SFT uses a different filing index construction: the batch_bundle_code_part is
	 * reconstructed from batch, bundle, and page as:
	 *   batch * 10^6 + bundle * 10^3 + page
	 * and the filing index is str(batch_bundle_code_part) + reversed padded page number.
	 * 
	 * @param batchNumber the batch number (parsed from format SFT/batch-bundle-page)
	 * @param bundleNumber the bundle number
	 * @param recordNumber the page/record number
	 * @return two check characters from the alphabet
	 */
	private String generateSftCheckCharacters(long batchNumber, long bundleNumber, long recordNumber) {
		// Reconstruct the full batch_bundle_code_part from its components
		long batchBundleCodePart = (batchNumber * 1_000_000) + (bundleNumber * 1_000 + recordNumber);
		
		// Pad record number to the specified width and reverse it
		String recordNumberPadded = String.format("%0" + RECORD_NUMBER_WIDTH + "d", recordNumber);
		String reversedRecord = new StringBuilder(recordNumberPadded).reverse().toString();
		
		// Build filing index: batch_bundle_code_part + reversed_record_number
		String filingIndexString = String.valueOf(batchBundleCodePart) + reversedRecord;
		long filingIndex = Long.parseLong(filingIndexString);
		
		// Calculate check number using Mod 223 formula
		long checkNumber = (-(filingIndex + SFT_PROGTOOL_CODE)) % MODULO;
		
		// Handle negative modulo result
		if (checkNumber < 0) {
			checkNumber += MODULO;
		}
		
		// Convert to base-15 representation (2 characters)
		char firstChar = ALPHABET.charAt((int) (checkNumber / BASE));
		char secondChar = ALPHABET.charAt((int) (checkNumber % BASE));
		
		return String.valueOf(firstChar) + secondChar;
	}
	
	/**
	 * Extract check digits from an identifier.
	 * Check digits are the last 2 characters before an optional trailing slash.
	 * 
	 * @param identifier the full identifier
	 * @return the check digits, or null if identifier is too short
	 */
	private String extractCheckDigits(String identifier) {
		// Remove trailing non-alphanumeric characters and trailing slash
		String cleaned = identifier.replaceAll("[^A-Z0-9/-]+$", "").replaceAll("/$", "");
		
		if (cleaned.length() < CHECK_DIGIT_LENGTH) {
			return null;
		}
		
		return cleaned.substring(cleaned.length() - CHECK_DIGIT_LENGTH);
	}
	
	/**
	 * Check if the given string is a valid check digit format.
	 * Valid check digits must be exactly 2 characters from the alphabet.
	 * 
	 * @param checkDigits the check digits to validate
	 * @return true if valid format, false otherwise
	 */
	private boolean isValidCheckDigitFormat(String checkDigits) {
		if (checkDigits.length() != CHECK_DIGIT_LENGTH) {
			return false;
		}
		
		for (char c : checkDigits.toCharArray()) {
			if (ALPHABET.indexOf(c) < 0) {
				return false;
			}
		}
		
		return true;
	}
	
	/**
	 * Remove check digits from an identifier.
	 * 
	 * @param identifier the full identifier
	 * @param checkDigits the check digits to remove
	 * @return the identifier without check digits
	 */
	private String removeCheckDigits(String identifier, String checkDigits) {
		// Find the last occurrence of the check digits and remove them
		int checkDigitIndex = identifier.lastIndexOf(checkDigits);
		if (checkDigitIndex > 0) {
			return identifier.substring(0, checkDigitIndex);
		}
		return identifier;
	}
	
	/**
	 * Validate check digits against the identifier components.
	 * If prefix is present, validates against that specific progtool code.
	 * If no prefix, validates against all valid progtool codes.
	 * 
	 * @param components the parsed identifier components
	 * @param checkDigits the check digits to validate
	 * @return true if check digits are valid
	 */
	private boolean validateCheckDigits(IdentifierComponents components, String checkDigits) {
		// If prefix was detected, validate with that specific progtool code
		if (components.progtoolCode != null) {
			String expected;
			if (components.progtoolCode == SFT_PROGTOOL_CODE) {
				expected = generateSftCheckCharacters(components.batchNumber, components.bookNumber, components.recordNumber);
			} else {
				expected = generateCheckCharacters(
					components.batchNumber,
					components.bookNumber, 
					components.recordNumber, 
					components.progtoolCode
				);
			}
			return expected.equals(checkDigits);
		}
		
		// No prefix detected - try all valid progtool codes
		for (int progtoolCode : VALID_PROGTOOL_CODES) {
			String expected;
			if (progtoolCode == SFT_PROGTOOL_CODE) {
				expected = generateSftCheckCharacters(components.batchNumber, components.bookNumber, components.recordNumber);
			} else {
				expected = generateCheckCharacters(
					components.batchNumber,
					components.bookNumber, 
					components.recordNumber, 
					progtoolCode
				);
			}
			if (expected.equals(checkDigits)) {
				return true;
			}
		}
		
		return false;
	}
	
	/**
	 * Helper class to hold parsed identifier components
	 */
	private static class IdentifierComponents {
		final long batchNumber;
		final long bookNumber;
		final long recordNumber;
		final Integer progtoolCode;  // null if no prefix detected
		
		IdentifierComponents(long batchNumber, long bookNumber, long recordNumber, Integer progtoolCode) {
			this.batchNumber = batchNumber;
			this.bookNumber = bookNumber;
			this.recordNumber = recordNumber;
			this.progtoolCode = progtoolCode;
		}
	}
}
