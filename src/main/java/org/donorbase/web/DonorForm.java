package org.donorbase.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.donorbase.domain.Donor;

/** Backing bean for the create/edit donor form. */
public class DonorForm {

    @NotBlank(message = "First name is required")
    @Size(max = 120, message = "Keep the first name under 120 characters")
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 120, message = "Keep the last name under 120 characters")
    private String lastName;

    @Email(message = "Enter a valid email address")
    @Size(max = 254, message = "Keep the email under 254 characters")
    private String email;

    @Size(max = 40, message = "Keep the phone under 40 characters")
    private String phone;

    @Size(max = 160, message = "Keep the street under 160 characters")
    private String street;

    @Size(max = 120, message = "Keep the city under 120 characters")
    private String city;

    @Size(max = 80, message = "Keep the state under 80 characters")
    private String state;

    @Size(max = 24, message = "Keep the postal code under 24 characters")
    private String postalCode;

    @Size(max = 4000, message = "Keep notes under 4000 characters")
    private String notes;

    public static DonorForm from(Donor donor) {
        DonorForm form = new DonorForm();
        form.setFirstName(donor.getFirstName());
        form.setLastName(donor.getLastName());
        form.setEmail(donor.getEmail());
        form.setPhone(donor.getPhone());
        form.setStreet(donor.getStreet());
        form.setCity(donor.getCity());
        form.setState(donor.getState());
        form.setPostalCode(donor.getPostalCode());
        form.setNotes(donor.getNotes());
        return form;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getStreet() {
        return street;
    }

    public void setStreet(String street) {
        this.street = street;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(String postalCode) {
        this.postalCode = postalCode;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
