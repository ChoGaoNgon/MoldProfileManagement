package vn.htmp.moldprofile.framework.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import vn.htmp.moldprofile.framework.validation.annotation.SelectionRequired;
import org.apache.commons.lang3.StringUtils;

/**
 * Selection required Validate
 *
 */
public class SelectionRequiredValidator implements ConstraintValidator<SelectionRequired, String> {

	public void initialize(SelectionRequired parameters) {
		validateParameters();
	}

	public boolean isValid(String value, ConstraintValidatorContext constraintValidatorContext) {
		if (StringUtils.isNotBlank(value) && !value.equals("-1")) {
			return true;
		} else {
			return false;
		}
	}

	private void validateParameters() {
		// Do nothing because don't have value need initialize
	}
}
