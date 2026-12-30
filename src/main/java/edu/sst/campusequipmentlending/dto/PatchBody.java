package edu.sst.campusequipmentlending.dto;

import java.util.Set;

/** A PATCH body that remembers which properties were sent as an explicit null. */
public interface PatchBody {

    Set<String> explicitNulls();
}
