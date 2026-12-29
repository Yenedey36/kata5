package software.ulpgc.kata5.ports;

public interface ServiceRegistry {
    void register(String serviceId, String serviceName, String host, int port);
    void deregister(String serviceId);
}
