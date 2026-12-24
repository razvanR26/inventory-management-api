package com.inventory.common.jackson;

import com.inventory.common.PatchField;
import org.springframework.stereotype.Component;
import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.DeserializationConfig;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.deser.Deserializers;

@Component
public class PatchFieldDeserializerProvider extends Deserializers.Base {

    @Override
    public boolean hasDeserializerFor(DeserializationConfig config, Class<?> valueType) {
        return valueType == PatchField.class;
    }

    @Override
    public ValueDeserializer<?> findBeanDeserializer(JavaType type, DeserializationConfig config, BeanDescription.Supplier beanDescRef) {
        if(type.getRawClass() == PatchField.class) {
            return new PatchFieldDeserializer<>(type.containedType(0));
        }
        return null;
    }
}