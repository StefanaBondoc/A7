package model.statement;

import exceptions.MyException;
import model.ProgramState;
import model.adt.IDict;
import model.adt.IStack;
import model.adt.MyStack;
import model.type.IType;
import model.value.IValue;

//SymTable is cloned. Heap, FileTable, and Output are shared .

public class ForkStmt implements IStmt{
    private IStmt statement;
    public ForkStmt(IStmt statement) {
        this.statement = statement;
    }

    @Override
    public ProgramState execute(ProgramState prg) throws MyException {
        // create new Execution Stack
        IStack<IStmt> newStack = new MyStack<>();

        // clone the Symbol Table (deep copy)
        IDict<String, IValue> newSymTable = prg.getSymTable().deepCopy();

        // everything else is SHARED
        // Create new ProgramState (Thread)
        return new ProgramState(
                newStack,
                newSymTable,
                prg.getOutput(),
                statement,
                prg.getFileTable(),
                prg.getHeap()
        );
    }

    @Override
    public IStmt deepCopy() {
        return new ForkStmt(statement.deepCopy());
    }

    @Override
    public String toString() {
        return "fork(" + statement.toString() + ")";
    }

    @Override
    public IDict<String, IType> typecheck(IDict<String, IType> typeEnv) throws MyException {
        statement.typecheck(typeEnv.deepCopy());
        return typeEnv;
    }
}
