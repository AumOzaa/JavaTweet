package DataModelPackage;
import java.util.Date;

public class ProfileDetails {
    private String description;
    private Date birthdate;
    private byte[] profilePic;

    public ProfileDetails(String description, Date birthdate, byte[] profilePic) {
        this.description = description;
        this.birthdate = birthdate;
        this.profilePic = profilePic;
    }

    public String getDescription() { 
        return description; 
    }
    
    public Date getBirthdate() { 
        return birthdate; 
    }
    
    public byte[] getProfilePic() { 
        return profilePic; 
    }
}