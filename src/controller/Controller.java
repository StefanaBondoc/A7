package controller;
import exceptions.MyException;
import exceptions.StackException;
import model.ProgramState;
import model.adt.IStack;
import model.statement.IStmt;
import model.value.IValue;
import model.value.RefValue;
import repository.IRepository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;
import java.util.stream.Stream;


public class Controller {
    private IRepository repository;
    private boolean displayFlag;
    private ExecutorService executor;

    ///getter for gui
    public IRepository getRepository() {
        return repository;
    }

    public Controller(IRepository repository) {
        this.repository = repository;
        this.displayFlag = false;
        // --- ADDED FOR GUI ---
        this.executor = Executors.newFixedThreadPool(2);
    }

    public void setDisplayFlag(boolean value) {
        this.displayFlag = value;
    }


    //public ProgramState getCurrentProgramState() {
    //    return repository.getCurrentProgramState();
    //}

    public List<ProgramState> removeCompletedPrg(List<ProgramState> inPrgList) {
        return inPrgList.stream()
                .filter(p -> p.isNotCompleted())
                .collect(Collectors.toList());
    }

    //Garbage Collector
    //this method retrieves all addresses currently used in a collection of values
    // Garbage Collector Helper
    private List<Integer> getAddrFromSymTable(Collection<IValue> symTableValues) {
        return symTableValues.stream()
                .filter(v -> v instanceof RefValue)
                .map(v -> { RefValue v1 = (RefValue) v; return v1.getAddress(); })
                .collect(Collectors.toList());
    }

    //Safe Garbage Collector
    //Keeps addresses that are in the SymTable OR referenced by other Heap values
    private Map<Integer, IValue> safeGarbageCollector(List<Integer> symTableAddr, Map<Integer, IValue> heap) {
        // We need to find all reachable addresses.
        // 1. Start with addresses directly in Symbol Table.
        // 2. Add addresses referenced by the Heap values at those addresses.
        // (simple approach to get ALL addresses referenced by ANY value in the Heap + SymTable)

        List<Integer> heapReferencedAddresses = getAddrFromSymTable(heap.values());

        // combine SymTable addresses and Heap-referenced addresses
        List<Integer> allReferencedAddresses = Stream.concat(symTableAddr.stream(), heapReferencedAddresses.stream())
                .distinct()
                .collect(Collectors.toList());

        //iterates over the current heap entries using a stream
        //keeps only entries whose key is contained in allReferencedAddresses.
        //collects the filtered entries back into a Map<Integer, IValue> using each entry's key and value.
        return heap.entrySet().stream()
                .filter(e -> allReferencedAddresses.contains(e.getKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    // Concurrent Garbage Collector (Safe)
    // Modified to handle MULTIPLE symbol tables
    public void conservativeGarbageCollector(List<ProgramState> programStates) {
        // 1. Get all addresses from ALL symbol tables
        List<Integer> symTableAddresses = programStates.stream()
                .map(p -> p.getSymTable().getContent().values())
                .map(this::getAddrFromSymTable)
                .flatMap(Collection::stream)
                .collect(Collectors.toList());

        // 2. Get heap from the first program (since it's shared)
        if (programStates.isEmpty()) return;
        Map<Integer, IValue> heap = programStates.get(0).getHeap().getContent();

        // 3. Call safe garbage collector
        Map<Integer, IValue> newHeap = safeGarbageCollector(symTableAddresses, heap);

        // 4. Update the heap (shared among all)
        programStates.get(0).getHeap().setContent(newHeap);
    }

    //// Changed to public so the GUI can call it
    public void oneStepForAllPrg(List<ProgramState> prgList) throws InterruptedException {
        // Log before execution
        prgList.forEach(prg -> {
            try {
                repository.logProgramStateExec(prg);
                if(displayFlag) System.out.println(prg.toString());
            } catch (MyException e) {
                System.out.println(e.getMessage());
            }
        });

        // Prepare list of callables (run concurrently)
        List<Callable<ProgramState>> callList = prgList.stream()
                .map((ProgramState p) -> (Callable<ProgramState>) (p::oneStep))
                .collect(Collectors.toList());// Add new threads (from ForkStmt) to existing list

        // Start execution
        List<ProgramState> newPrgList = executor.invokeAll(callList).stream()
                .map(future -> {
                    try {
                        return future.get();
                    } catch (Exception e) {
                        System.out.println("Error in concurrent execution: " + e.getMessage());
                        return null;
                    }
                })
                .filter(Objects::nonNull) // Remove nulls [cite: 349]
                .collect(Collectors.toList());

        // Add new threads to existing list [cite: 351]
        prgList.addAll(newPrgList);

        // Log after execution
        prgList.forEach(prg -> {
            try {
                repository.logProgramStateExec(prg);
                if(displayFlag) System.out.println(prg.toString());
            } catch (MyException e) {
                System.out.println(e.getMessage());
            }
        });

        // Update repository
        repository.setPrgList(prgList);
    }

    /*
    public ProgramState oneStep(ProgramState prg) throws MyException {
        IStack<IStmt> stack = prg.getExecStack();
        if (stack.isEmpty()) {
            throw new MyException("Program state stack is empty");
        }

        IStmt currentStmt;
        try {
            currentStmt = stack.pop();
        } catch (StackException e) {
            throw new MyException("Error popping from stack: " + e.getMessage());
        }
        //
        return currentStmt.execute(prg);
    }
    */

    /*
    public void allSteps() throws MyException {
        ProgramState currentProgram = repository.getCurrentProgramState();
        repository.logProgramStateExec(currentProgram);
        System.out.println("--- Initial Program State ---");
        System.out.println(currentProgram.toString());
        while (!currentProgram.getExecStack().isEmpty()) {
            //oneStep(currentProgram);
            currentProgram = oneStep(currentProgram);

            currentProgram.getHeap().setContent(
                    safeGarbageCollector(
                            getAddrFromSymTable(currentProgram.getSymTable().getContent().values()),
                            currentProgram.getHeap().getContent()
                    )
            );

            repository.logProgramStateExec(currentProgram);

            if (this.displayFlag) {

                System.out.println("--- Next Step ---");
                System.out.println(currentProgram.toString());
            }
        }

        // (check avoids printing it twice if the flag was on)
        if (!this.displayFlag) {
            //repository.logProgramStateExec(currentProgram);
            System.out.println("--- Final Program State ---");
            System.out.println(currentProgram.toString());
        }
    }
    */

    public void allSteps() throws MyException {
        // 1. Initialize Thread Pool
        executor = Executors.newFixedThreadPool(2);

        // 2. Get initial program list and remove completed ones
        List<ProgramState> prgList = removeCompletedPrg(repository.getPrgList());

        // 3. Loop while there are still active threads
        while (prgList.size() > 0) {
            // Garbage Collection (on ALL threads)
            conservativeGarbageCollector(prgList);

            // Execute One Step for ALL threads
            try {
                oneStepForAllPrg(prgList);
            } catch (InterruptedException e) {
                throw new MyException("Execution interrupted: " + e.getMessage());
            }

            // Remove completed programs again
            prgList = removeCompletedPrg(repository.getPrgList());
        }

        // 4. Shutdown executor
        executor.shutdownNow();

        // 5. Final Repo Update
        repository.setPrgList(prgList);
    }
}
