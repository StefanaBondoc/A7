package gui;

import controller.Controller;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import model.ProgramState;
import model.adt.IHeap;
import model.statement.IStmt;
import model.value.IValue;

import java.net.URL;
import java.util.*;
import java.util.stream.Collectors;

public class MainWindowController implements Initializable {

    @FXML private TextField numberOfProgramStatesTextField;
    @FXML private TableView<HeapEntry> heapTableView;
    @FXML private TableColumn<HeapEntry, Integer> addressColumn;
    @FXML private TableColumn<HeapEntry, String> valueColumn;
    @FXML private ListView<String> outputListView;
    @FXML private ListView<String> fileTableListView;
    @FXML private ListView<Integer> programStateListListView;
    @FXML private TableView<SymTableEntry> symbolTableView;
    @FXML private TableColumn<SymTableEntry, String> variableNameColumn;
    @FXML private TableColumn<SymTableEntry, String> variableValueColumn;
    @FXML private ListView<String> executionStackListView;
    @FXML private Button runOneStepButton;

    private Controller controller;

    public void setController(Controller controller) {
        this.controller = controller;
        populateAll();
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // Initialize Table Columns
        addressColumn.setCellValueFactory(new PropertyValueFactory<>("address"));
        valueColumn.setCellValueFactory(new PropertyValueFactory<>("value"));
        variableNameColumn.setCellValueFactory(new PropertyValueFactory<>("variableName"));
        variableValueColumn.setCellValueFactory(new PropertyValueFactory<>("value"));

        // Add listener to Program State List to switch SymTable/ExeStack view
        programStateListListView.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) -> populateSymTableAndExeStack(getCurrentProgramState())
        );

        // Select the first program state by default if available
        programStateListListView.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
    }

    private ProgramState getCurrentProgramState() {
        if (controller.getRepository().getPrgList().isEmpty()) {
            return null;
        }
        int currentId = programStateListListView.getSelectionModel().getSelectedIndex();
        if (currentId == -1) {
            return controller.getRepository().getPrgList().get(0);
        }
        return controller.getRepository().getPrgList().get(currentId);
    }

    private void populateAll() {
        populateHeap();
        populateOutput();
        populateFileTable();
        populateProgramStateIdentifiers();

        // Populate SymTable and ExeStack based on current selection
        populateSymTableAndExeStack(getCurrentProgramState());

        // Update number of program states
        numberOfProgramStatesTextField.setText(Integer.toString(controller.getRepository().getPrgList().size()));
    }

    @FXML
    private void runOneStep() {
        if (controller == null) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setContentText("No program selected!");
            alert.showAndWait();
            return;
        }

        try {
            // 1. Get the list of programs
            List<ProgramState> programStates = controller.getRepository().getPrgList();

            if (programStates.size() > 0) {
                // 2. Call Garbage Collector
                controller.conservativeGarbageCollector(programStates);

                // 3. Run One Step
                controller.oneStepForAllPrg(programStates);

                // update UI
                populateAll();

                // 4. Remove Completed Programs
                // (You need to make removeCompletedPrg PUBLIC in Controller for this to work)
                programStates = controller.removeCompletedPrg(controller.getRepository().getPrgList());

                // 5. Update the repository
                controller.getRepository().setPrgList(programStates);

            }

            // If list is empty after the step, the program is done
            if (controller.getRepository().getPrgList().isEmpty()) {
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Execution Finished");
                alert.setContentText("Program execution finished!");
                alert.showAndWait();
                runOneStepButton.setDisable(true);
            }

        } catch (InterruptedException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    private void populateHeap() {
        // SAFETY CHECK
        if (controller.getRepository().getPrgList().isEmpty()) return;

        IHeap<Integer, IValue> heap = controller.getRepository().getPrgList().get(0).getHeap();
        List<HeapEntry> heapEntries = new ArrayList<>();

        for (Map.Entry<Integer, IValue> entry : heap.getContent().entrySet()) {
            heapEntries.add(new HeapEntry(entry.getKey(), entry.getValue()));
        }
        heapTableView.setItems(FXCollections.observableArrayList(heapEntries));
    }

    private void populateOutput() {
        // SAFETY CHECK
        if (controller.getRepository().getPrgList().isEmpty()) return;

        List<String> output = new ArrayList<>();
        // Assuming MyList has a getList() or similar to iterate
        // Depending on your implementation, you might need to iterate differently
        for (IValue value : controller.getRepository().getPrgList().get(0).getOutput().getList()) {
            output.add(value.toString());
        }
        outputListView.setItems(FXCollections.observableArrayList(output));
    }

    private void populateFileTable() {
        // SAFETY CHECK
        if (controller.getRepository().getPrgList().isEmpty()) return;

        List<String> files = new ArrayList<>();
        for (Object fileName : controller.getRepository().getPrgList().get(0).getFileTable().getContent().keySet()) {
            files.add(fileName.toString());
        }
        fileTableListView.setItems(FXCollections.observableArrayList(files));
    }

    private void populateProgramStateIdentifiers() {
        List<ProgramState> programStates = controller.getRepository().getPrgList();
        List<Integer> idList = programStates.stream().map(ProgramState::getId).collect(Collectors.toList());
        programStateListListView.setItems(FXCollections.observableArrayList(idList));

        // Auto-select first item if nothing selected and items exist
        if (programStateListListView.getSelectionModel().getSelectedItems().isEmpty() && !idList.isEmpty()) {
            programStateListListView.getSelectionModel().select(0);
        }
    }

    private void populateSymTableAndExeStack(ProgramState state) {
        if (state != null) {
            // SymTable
            List<SymTableEntry> symTableEntries = new ArrayList<>();
            for (Map.Entry<String, IValue> entry : state.getSymTable().getContent().entrySet()) {
                symTableEntries.add(new SymTableEntry(entry.getKey(), entry.getValue()));
            }
            symbolTableView.setItems(FXCollections.observableArrayList(symTableEntries));

            // ExeStack (Top to Bottom)
            List<String> exeStackStr = new ArrayList<>();
            // Assuming your stack implementation allows iteration or getting a list
            for (IStmt stmt : state.getExecStack().getList()) { // You might need getReversed() here depending on your ADT
                exeStackStr.add(stmt.toString());
            }
            // Reverse to show Top at the top of the list if needed
            // Collections.reverse(exeStackStr);
            executionStackListView.setItems(FXCollections.observableArrayList(exeStackStr));
        } else {
            symbolTableView.setItems(FXCollections.observableArrayList());
            executionStackListView.setItems(FXCollections.observableArrayList());
        }
    }
}