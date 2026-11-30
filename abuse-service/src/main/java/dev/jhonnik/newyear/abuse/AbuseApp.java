package dev.jhonnik.newyear.abuse;

import com.mongodb.reactivestreams.client.MongoClient;
import com.mongodb.reactivestreams.client.MongoDatabase;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.base.BaseServiceApp;
import dev.matswuuu.simulator.base.ServiceContext;
import dev.matswuuu.simulator.mongo.MongoConfig;
import lombok.extern.slf4j.Slf4j;

/**
 * Standalone service that owns the cross-realm abuse state of the new-year simulator.
 * Idles when {@code newYear.abuse.enabled} is not set.
 */
@Slf4j
public class AbuseApp extends BaseServiceApp {

    private ConfigSupplier<AbuseConfig> abuseConfig;
    private ConfigSupplier<MongoConfig> mongoConfig;
    private AbuseService abuseService;

    @Override
    public void initServices(ServiceContext context) {
        initConfigs(configService -> {
            this.abuseConfig = configService.registerConfig(AbuseConfig.class, "newYear.abuse");
            this.mongoConfig = registerMongoConfig(configService);
        });
        initRealmService(context);

        if (!abuseConfig.get().isEnabled()) {
            log.info("Abuse service is disabled.");
            return;
        }

        MongoClient mongoClient = initMongo(mongoConfig);
        MongoDatabase database = initDatabase(mongoClient, mongoConfig);

        this.abuseService = new AbuseService(context.getSocketClient(), context.getExecutor(), database, abuseConfig);
        abuseService.init();
    }

    @Override
    public void destroyServices() {
        if (abuseService != null) {
            abuseService.destroy();
        }
    }

}
