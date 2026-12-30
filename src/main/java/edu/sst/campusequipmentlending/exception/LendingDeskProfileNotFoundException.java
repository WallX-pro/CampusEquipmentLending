package edu.sst.campusequipmentlending.exception;

public class LendingDeskProfileNotFoundException extends RuntimeException {

    public LendingDeskProfileNotFoundException(Long id) {
        super("Lending desk profile " + id + " was not found");
    }
}
