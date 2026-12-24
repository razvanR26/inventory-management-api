package com.inventory.common.jackson;

import com.inventory.common.PatchField;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.*;

public class PatchFieldDeserializer<T> extends ValueDeserializer<PatchField<T>> {

    private final JavaType valueType;

    public PatchFieldDeserializer(JavaType valueType) {
        this.valueType = valueType;
    }

    @Override
    public PatchField<T> deserialize(JsonParser parser, DeserializationContext context) throws JacksonException {
        T contextValue = context.readValue(parser, valueType);
        PatchField<T> patchField = new PatchField<>();
        patchField.setValue(contextValue);
        return patchField;
    }

    @Override
    public PatchField<T> getNullValue(DeserializationContext context) {
       PatchField<T> patchField = new PatchField<>();
       patchField.markPresent();
       return patchField;
    }
}