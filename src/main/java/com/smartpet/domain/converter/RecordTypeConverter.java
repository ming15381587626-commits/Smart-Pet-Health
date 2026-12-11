package com.smartpet.domain.converter;

import com.smartpet.domain.RecordType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class RecordTypeConverter implements AttributeConverter<RecordType, String> {

    @Override
    public String convertToDatabaseColumn(RecordType attribute) {
        return attribute == null ? null : attribute.label();
    }

    @Override
    public RecordType convertToEntityAttribute(String dbData) {
        return dbData == null ? null : RecordType.fromLabel(dbData);
    }
}
