package com.jobhunt.source;

import com.jobhunt.model.Job;
import java.util.List;

// A place jobs come from. To add a new site, write one more class that implements this; Spring finds it by itself.
public interface JobSource {
    String name();
    boolean enabled();
    List<Job> search(String query, String location);
}
