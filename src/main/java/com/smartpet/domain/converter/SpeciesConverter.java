package com.smartpet.domain.converter;

import com.smartpet.domain.Species;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class SpeciesConverter implements AttributeConverter<Species, String> {

    @Override
    public String convertToDatabaseColumn(Species attribute) {
        return attribute == null ? null : attribute.label();
    }

    @Override
    public Species convertToEntityAttribute(String dbData) {
        return dbData == null ? null : Species.fromLabel(dbData);
    }
}
