package gui;

import javafx.beans.property.SimpleStringProperty;
import model.value.IValue;

public class SymTableEntry {
    private final SimpleStringProperty variableName;
    private final SimpleStringProperty value;

    public SymTableEntry(String variableName, IValue value) {
        this.variableName = new SimpleStringProperty(variableName);
        this.value = new SimpleStringProperty(value.toString());
    }

    public String getVariableName() { return variableName.get(); }
    public void setVariableName(String variableName) { this.variableName.set(variableName); }
    public SimpleStringProperty variableNameProperty() { return variableName; }

    public String getValue() { return value.get(); }
    public void setValue(String value) { this.value.set(value); }
    public SimpleStringProperty valueProperty() { return value; }
}