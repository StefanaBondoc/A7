package gui;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import model.value.IValue;

public class HeapEntry {
    private final SimpleIntegerProperty address;
    private final SimpleStringProperty value;

    public HeapEntry(Integer address, IValue value) {
        this.address = new SimpleIntegerProperty(address);
        this.value = new SimpleStringProperty(value.toString());
    }

    public int getAddress() { return address.get(); }
    public void setAddress(int address) { this.address.set(address); }
    public SimpleIntegerProperty addressProperty() { return address; }

    public String getValue() { return value.get(); }
    public void setValue(String value) { this.value.set(value); }
    public SimpleStringProperty valueProperty() { return value; }
}