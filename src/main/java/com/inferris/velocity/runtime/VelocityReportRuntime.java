package com.inferris.velocity.runtime;

import com.google.inject.Inject;
import com.inferris.common.event.ReportEvent;
import com.inferris.common.event.ReportEventService;
import com.inferris.common.redis.RedisSubscription;
import com.inferris.velocity.staff.VelocityStaffBroadcaster;
import net.kyori.adventure.text.Component;
import org.slf4j.Logger;

public class VelocityReportRuntime implements AutoCloseable {
    private final Logger logger;
    private final ReportEventService reportEvents;
    private final VelocityStaffBroadcaster staffBroadcaster;
    private RedisSubscription subscription;

    @Inject
    public VelocityReportRuntime(
            Logger logger,
            ReportEventService reportEvents,
            VelocityStaffBroadcaster staffBroadcaster
    ) {
        this.logger = logger;
        this.reportEvents = reportEvents;
        this.staffBroadcaster = staffBroadcaster;
    }

    public void start() {
        if (subscription != null) {
            return;
        }
        subscription = reportEvents.subscribe(event -> {
            if (event != null && event.isCreated() && event.report() != null) {
                staffBroadcaster.broadcast(
                        Component.text("[Report] #" + event.report().id() + " " + event.report().selectedReason()),
                        "report notification"
                );
            }
        });
        logger.info("Subscribed to Inferris report events.");
    }

    @Override
    public void close() {
        if (subscription != null) {
            subscription.close();
            subscription = null;
        }
    }
}
