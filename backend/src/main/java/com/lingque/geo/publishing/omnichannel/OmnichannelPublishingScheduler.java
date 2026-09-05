package com.lingque.geo.publishing.omnichannel;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OmnichannelPublishingScheduler {
    private final OmnichannelPublishingService service;
    public OmnichannelPublishingScheduler(OmnichannelPublishingService service) { this.service = service; }
    @Scheduled(cron = "0 * * * * ?")
    @SchedulerLock(name = "OmnichannelPublishingScheduler.executeDueJobs", lockAtMostFor = "10m")
    public void executeDueJobs() { service.executeDueJobs(); }
}
