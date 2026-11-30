package cl.duoc.snkrs.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class TallasConverter implements AttributeConverter<List<String>, String> {

    @Override
    public String convertToDatabaseColumn(List<String> tallas) {
        return tallas == null ? "" : String.join(",", tallas);
    }

    @Override
    public List<String> convertToEntityAttribute(String valor) {
        if (valor == null || valor.isBlank()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(valor.split(",")));
    }
}
