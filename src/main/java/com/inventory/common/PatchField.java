package com.inventory.common;

public class PatchField <T>{

    private boolean present;
    private T value;

    public PatchField(){
    }

    public void setValue(T value) {
        present = true;
        this.value = value;
    }

    public void markPresent() {
        present = true;
    }

    public boolean isPresent() {
        return present;
    }

    public T getValue() {
        return value;
    }
}