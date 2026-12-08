package com.amituofo.common.kit.remote;

import java.rmi.NoSuchObjectException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.amituofo.common.util.StringUtils;

public final class RMIHosts {
	public static final int DEFAULT_REGISTRY_PORT = 1099;

	private static final Map<Integer, Registry> REGISTRY_MAP = new HashMap<>();

	private RMIHosts() {
	}

	public static Registry create() throws RemoteException {
		return create(false, DEFAULT_REGISTRY_PORT);
	}

	public static Registry create(int port) throws RemoteException {
		return create(false, port);
	}

	public static Registry create(boolean isLocalhost, int port) throws RemoteException {
		int targetPort = normalizePort(port);
		synchronized (REGISTRY_MAP) {
			Registry existing = REGISTRY_MAP.get(targetPort);
			if (existing != null) {
				return existing;
			}

			Registry registry = createRegistry(isLocalhost, targetPort);
			REGISTRY_MAP.put(targetPort, registry);
			return registry;
		}
	}

	public static Registry get(int port) {
		int targetPort = normalizePort(port);
		synchronized (REGISTRY_MAP) {
			return REGISTRY_MAP.get(targetPort);
		}
	}

	public static boolean isRunning(int port) {
		return get(port) != null;
	}

	public static Set<Integer> getPorts() {
		synchronized (REGISTRY_MAP) {
			return Collections.unmodifiableSet(new HashSet<>(REGISTRY_MAP.keySet()));
		}
	}

	public static boolean stop(int port) throws NoSuchObjectException {
		int targetPort = normalizePort(port);
		synchronized (REGISTRY_MAP) {
			Registry registry = REGISTRY_MAP.remove(targetPort);
			if (registry == null) {
				return false;
			}
			return UnicastRemoteObject.unexportObject(registry, true);
		}
	}

	public static void stopAll() {
		synchronized (REGISTRY_MAP) {
			for (Registry registry : REGISTRY_MAP.values()) {
				try {
					UnicastRemoteObject.unexportObject(registry, true);
				} catch (NoSuchObjectException e) {
					// Already unexported
				}
			}
			REGISTRY_MAP.clear();
		}
	}

	private static int normalizePort(int port) {
		return port <= 0 ? DEFAULT_REGISTRY_PORT : port;
	}

	private static Registry createRegistry(boolean isLocalhost, int port) throws RemoteException {
		if (isLocalhost) {
			String previousHostname = System.getProperty("java.rmi.server.hostname");
			try {
				// 仅在创建本地 Registry 时临时设置为 127.0.0.1，避免污染同一 JVM 内其他对外 RMI 服务
				System.setProperty("java.rmi.server.hostname", "127.0.0.1");
				LocalRMIServerSocketFactory localFactory = new LocalRMIServerSocketFactory();
				// 限制 Registry 仅监听 127.0.0.1；客户端工厂传 null 使用默认 Socket 连接
				return LocateRegistry.createRegistry(port, null, localFactory);
			} finally {
				if (previousHostname == null) {
					System.clearProperty("java.rmi.server.hostname");
				} else {
					System.setProperty("java.rmi.server.hostname", previousHostname);
				}
			}
		}

		return LocateRegistry.createRegistry(port);
	}

}
