 package repository;
 
import java.util.ArrayList;

import java.util.List;
 
import com.mongodb.client.MongoCollection;

import com.mongodb.client.model.Filters;

import com.mongodb.client.model.Updates;
 
import config.MongoDBConfig;

import model.DeviceToken;
 
public class DeviceTokenRepository {
 
    private final MongoCollection<DeviceToken> collection;
 
    public DeviceTokenRepository() {
 
        collection = MongoDBConfig.getDatabase()

                .getCollection("deviceTokens", DeviceToken.class);

    }
 
    public void save(DeviceToken token) {
 
        collection.insertOne(token);
 
        System.out.println(

                "Device token saved for bus: "

                        + token.getBusId()

        );

    }
 
    public List<DeviceToken> findActiveByBus(String busId) {
 
        return collection.find(
 
                Filters.and(

                        Filters.eq("busId", busId),

                        Filters.eq("active", true),

                        Filters.eq("completed", false)

                )
 
        ).into(new ArrayList<>());

    }
 
    public List<DeviceToken> findAllActive() {
 
        return collection.find(
 
                Filters.and(

                        Filters.eq("active", true),

                        Filters.eq("completed", false)

                )
 
        ).into(new ArrayList<>());

    }
 
    public void deactivate(String deviceToken) {
 
        collection.updateOne(
 
                Filters.eq("deviceToken", deviceToken),
 
                Updates.set("active", false)

        );

    }
    public void markCompleted(String deviceToken) {
 
        collection.updateOne(
 
                Filters.eq("deviceToken", deviceToken),
 
                Updates.set("completed", true)

        );
 
        collection.updateOne(
 
                Filters.eq("deviceToken", deviceToken),
 
                Updates.set("active", false)

        );

    }

}
 