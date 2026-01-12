package gui;

import controller.Controller;
import exceptions.MyException;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.stage.Stage;
import model.ProgramState;
import model.adt.*;
import model.expression.*;
import model.statement.*;
import model.type.*;
import model.value.BoolValue;
import model.value.IntValue;
import model.value.StringValue;
import repository.IRepository;
import repository.Repository;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class ProgramListController implements Initializable {

    @FXML
    private ListView<IStmt> programListView;

    @FXML
    private Button displayButton;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // Allow selecting only one program at a time
        programListView.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        // Populate the list with examples
        ObservableList<IStmt> examples = FXCollections.observableArrayList(
                createExample1(),
                createExample2(),
                createExample3(),
                createExample4(),
                createExample5(),
                createExample6(),
                createExample7()
        );
        programListView.setItems(examples);
    }

    @FXML
    private void displayProgram(ActionEvent actionEvent) {
        IStmt selectedStatement = programListView.getSelectionModel().getSelectedItem();

        if (selectedStatement == null) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setContentText("No program selected!");
            alert.showAndWait();
            return;
        }

        // TODO: Launch Main Window
        try {
            // 1. Create the Controller (Back-end)
            // Note: You must perform Type Checking here (A6) before execution!
            IDict<String, IType> typeEnv = new MyDict<>();
            selectedStatement.typecheck(typeEnv); // Validate types

            ProgramState prg = new ProgramState(new MyStack<>(), new MyDict<>(), new MyList<>(),
                    selectedStatement, new MyDict<>(), new MyHeap());
            IRepository repo = new Repository(prg, "log.txt");
            Controller controller = new Controller(repo);

            // 2. Load the Second Window (Front-end)
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/MainWindow.fxml"));
            Parent root = loader.load();// 3. Pass the Controller to the Second Window
            MainWindowController mainWindowController = loader.getController();
            mainWindowController.setController(controller);

            // 4. Show the Second Window
            Stage stage = new Stage();
            stage.setTitle("Interpreter Main Window");
            stage.setScene(new Scene(root, 800, 600));
            stage.show();} catch (MyException | IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    // --- PASTE YOUR EXAMPLES HERE (createExample1, etc.) ---
    // Make sure to remove "static" if you copy them from Interpreter
    private IStmt createExample1() {
        // int v; v=2; Print(v)
        return new CompStmt(
                new VarDeclStmt("v", new IntType()),
                new CompStmt(
                        new AssignStmt("v", new ValueExp(new IntValue(2))),
                        new PrintStmt(new VariableExp("v"))
                )
        );
    }

    // ... Copy the rest of your examples here ...
    private IStmt createExample2() {
        // int a; int b; a=2+3*5; b=a+1; Print(b)
        // Uses ArithmExpression with char operators, matching your uploaded files
        return new CompStmt(
                new VarDeclStmt("a", new IntType()),
                new CompStmt(
                        new VarDeclStmt("b", new IntType()),
                        new CompStmt(
                                new AssignStmt(
                                        "a",
                                        new ArithmExpression(
                                                new ValueExp(new IntValue(2)),
                                                new ArithmExpression(
                                                        new ValueExp(new IntValue(3)),
                                                        new ValueExp(new IntValue(5)),
                                                        '*' // char op
                                                ),
                                                '+' // char op
                                        )
                                ),
                                new CompStmt(
                                        new AssignStmt(
                                                "b",
                                                new ArithmExpression(
                                                        new VariableExp("a"),
                                                        new ValueExp(new IntValue(1)),
                                                        '+' // char op
                                                )
                                        ),
                                        new PrintStmt(new VariableExp("b"))
                                )
                        )
                )
        );}
    private IStmt createExample3() {
        // bool a; int v; a=true; (If a Then v=2 Else v=3); Print(v)
        return new CompStmt(
                new VarDeclStmt("a", new BoolType()),
                new CompStmt(
                        new VarDeclStmt("v", new IntType()),
                        new CompStmt(
                                new AssignStmt("a", new ValueExp(new BoolValue(true))),
                                new CompStmt(
                                        new IfStmt(
                                                new VariableExp("a"),
                                                new AssignStmt("v", new ValueExp(new IntValue(2))),
                                                new AssignStmt("v", new ValueExp(new IntValue(3)))
                                        ),
                                        new PrintStmt(new VariableExp("v"))
                                )
                        )
                )
        );
    }
    private IStmt createExample4() {
        // string varf; varf = "test.in"; openRFile(varf); int varc; readFile(varf, varc);
        // Print(varc); readFile(varf, varc); Print(varc); closeRFile(varf);
        return new CompStmt(
                new VarDeclStmt("varf", new StringType()), // Requires StringType
                new CompStmt(
                        new AssignStmt("varf", new ValueExp(new StringValue("test.in"))), // Requires StringValue
                        new CompStmt(
                                new OpenRFile(new VariableExp("varf")), // Requires OpenRFile
                                new CompStmt(
                                        new VarDeclStmt("varc", new IntType()),
                                        new CompStmt(
                                                new ReadFile(new VariableExp("varf"), "varc"), // Requires ReadFile
                                                new CompStmt(
                                                        new PrintStmt(new VariableExp("varc")),
                                                        new CompStmt(
                                                                new ReadFile(new VariableExp("varf"), "varc"),
                                                                new CompStmt(
                                                                        new PrintStmt(new VariableExp("varc")),
                                                                        new CloseRFile(new VariableExp("varf")) // Requires CloseRFile
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )
                )
        );
    }
    private IStmt createExample5() {
        // Ref int v; new(v,20); Ref Ref int a; new(a,v); new(v,30); print(rH(rH(a)))
        // This tests the Safe Garbage Collector
        return new CompStmt(
                new VarDeclStmt("v", new RefType(new IntType())),
                new CompStmt(
                        new NewStmt("v", new ValueExp(new IntValue(20))),
                        new CompStmt(
                                new VarDeclStmt("a", new RefType(new RefType(new IntType()))),
                                new CompStmt(
                                        new NewStmt("a", new VariableExp("v")),
                                        new CompStmt(
                                                new NewStmt("v", new ValueExp(new IntValue(30))),
                                                new PrintStmt(
                                                        new ReadHeapExp(new ReadHeapExp(new VariableExp("a")))
                                                ))
                                )
                        )
                )
        );
    }
    private IStmt createExample6() {
        // int v; v=4; (while (v>0) print(v);v=v-1); print(v)
        // This tests the While Statement
        return new CompStmt(
                new VarDeclStmt("v", new IntType()),
                new CompStmt(
                        new AssignStmt("v", new ValueExp(new IntValue(4))),
                        new CompStmt(
                                new WhileStmt(
                                        new RelExp(new VariableExp("v"), new ValueExp(new IntValue(0)), ">"),
                                        new CompStmt(
                                                new PrintStmt(new VariableExp("v")),
                                                new AssignStmt("v", new ArithmExpression(
                                                        new VariableExp("v"), new ValueExp(new IntValue(1)), '-'))
                                        )
                                ),
                                new PrintStmt(new VariableExp("v"))
                        )
                )
        );
    }

    private IStmt createExample7() {
        return new CompStmt(
                new VarDeclStmt("v", new IntType()),
                new CompStmt(
                        new VarDeclStmt("a", new RefType(new IntType())),
                        new CompStmt(
                                new AssignStmt("v", new ValueExp(new IntValue(10))),
                                new CompStmt(
                                        new NewStmt("a", new ValueExp(new IntValue(22))),
                                        new CompStmt(
                                                new ForkStmt(new CompStmt(
                                                        new WriteHeapStmt("a", new ValueExp(new IntValue(30))),
                                                        new CompStmt(
                                                                new AssignStmt("v", new ValueExp(new IntValue(32))),
                                                                new CompStmt(
                                                                        new PrintStmt(new VariableExp("v")),
                                                                        new PrintStmt(new ReadHeapExp(new VariableExp("a")))
                                                                )
                                                        )
                                                )),
                                                new CompStmt(
                                                        new PrintStmt(new VariableExp("v")),
                                                        new PrintStmt(new ReadHeapExp(new VariableExp("a")))
                                                )
                                        )
                                )
                        )
                )
        );
    }
}