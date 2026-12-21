package in.preptoplaced.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

// Deep links load React. Only the authenticated REST calls grant access to any data.
@Controller
public class AppPages {
    @GetMapping({"/app", "/app/{page}", "/login", "/register"})
    public String clientRoute() {
        return "forward:/index.html";
    }
}
