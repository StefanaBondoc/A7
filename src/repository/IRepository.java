package repository;

import exceptions.MyException;
import model.ProgramState;

import java.util.List;

public interface IRepository {
    void addProgramState(ProgramState prg);
    //Replaced getCurrentProgramState with getPrgList
    //ProgramState getCurrentProgramState();
    List<ProgramState> getPrgList();
    void setPrgList(List<ProgramState> prgList);
    void logProgramStateExec(ProgramState prg) throws MyException;
}
