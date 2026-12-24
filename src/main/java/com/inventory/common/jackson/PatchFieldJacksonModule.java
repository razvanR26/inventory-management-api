package com.inventory.common.jackson;

import org.springframework.stereotype.Component;
import tools.jackson.databind.module.SimpleModule;

@Component
public class PatchFieldJacksonModule extends SimpleModule {

    private final PatchFieldDeserializerProvider patchFieldDeserializerProvider;

    public PatchFieldJacksonModule(PatchFieldDeserializerProvider patchFieldDeserializerProvider) {
        this.patchFieldDeserializerProvider = patchFieldDeserializerProvider;
    }

    @Override
    public void setupModule(SetupContext context) {
        super.setupModule(context);
        context.addDeserializers(patchFieldDeserializerProvider);
    }
}