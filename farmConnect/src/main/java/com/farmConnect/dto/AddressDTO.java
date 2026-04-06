package com.farmConnect.dto;

import lombok.Data;

@Data
public class AddressDTO {
    private Long id;
    private String addressLine;
    private String city;
    private String pincode;
    private Boolean isDefault;
    private Double latitude;
    private Double longitude;
}
