package WildLifeRescue.model;

import WildLifeRescue.exceptions.InvalidReporterException;

public class Reporter {
    private final String name;
    private final String contactNumber;
    private final String email;

    public Reporter(String name, String contactNumber, String email) throws InvalidReporterException {

        //Checking if the name is not empty
        if(name == null || name.isBlank()){
            throw new InvalidReporterException("A reporter name is required.");
        }
        this.name = name.trim();

        // Checking of the phone number is valid and is not empty
        if(contactNumber == null || contactNumber.isBlank()){
            throw new InvalidReporterException("A reporter contact number is required.");
        }
        String phone = contactNumber.trim();
        if(!(phone.chars().allMatch(Character:: isDigit)) || phone.length() != 10){
            throw new InvalidReporterException("Contact number should contain 10 numbers.");
        }
        this.contactNumber = phone;

        //Checking if the email is valid
        if(email == null || email.isBlank()){
            this.email = "";
        }else if(!email.contains("@")) {
            throw new InvalidReporterException("Incorrect email");
        }else{
            this.email = email.trim();
        }


    }

    public String getName(){
        return name;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    public String getEmail() {
        return email;
    }

    @Override
    public String toString(){
        return name+" ("+contactNumber+")"+(email.isEmpty() ? "" : " Email: " + email);
    }
}
