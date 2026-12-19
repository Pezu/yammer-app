package com.yammer.controller;

import com.yammer.ws.RevisionWatchdog;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Which deployed revision answered. Public and secret-free: an instance asks the service's
 * public URL "who serves now?" to learn it was superseded by a deploy (see {@link RevisionWatchdog}).
 */
@RestController
@RequiredArgsConstructor
public class InstanceController {

    private final RevisionWatchdog watchdog;

    @GetMapping("/public/instance")
    public Map<String, String> instance() {
        return Map.of("revision", watchdog.revision());
    }
}
