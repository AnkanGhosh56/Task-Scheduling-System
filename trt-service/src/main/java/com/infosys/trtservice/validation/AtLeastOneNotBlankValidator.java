package com.infosys.trtservice.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.lang.reflect.Method;

public class AtLeastOneNotBlankValidator implements ConstraintValidator<AtLeastOneNotBlank, Object> {

    private String[] fieldNames;

    @Override
    public void initialize(AtLeastOneNotBlank annotation) {
        this.fieldNames = annotation.fieldNames();
    }

    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        if (value == null) return true;

        try {
            for (String fieldName : fieldNames) {
                String getterName = "get" + Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
                Method getter = value.getClass().getMethod(getterName);
                Object fieldValue = getter.invoke(value);

                if (fieldValue != null) {
                    String s = fieldValue.toString().trim();
                    if (!s.isEmpty()) {
                        return true; // at least one is filled
                    }
                }
            }
        } catch (Exception e) {
            return false;
        }
        return false;
    }
}
