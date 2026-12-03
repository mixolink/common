package com.amituofo.common.kit.remote;

import java.rmi.NoSuchObjectException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

public class RMIHost {
	public static final int DEFAULT_REGISTRY_PORT = 1099;

	private Registry registry = null;

	private static RMIHost instance = null;

	private RMIHost(int port) throws RemoteException {
		createRegistry(port);
	}

	public static RMIHost create(int port) throws RemoteException {
		if (instance == null) {
			instance = new RMIHost(port);
		}
		return instance;
	}

	public static void stop() throws NoSuchObjectException {
		if (instance != null) {
			boolean unexported = UnicastRemoteObject.unexportObject(instance.registry, true);
			instance = null;
		}
	}

	private Registry createRegistry(int port) throws RemoteException {
//		if (StringUtils.isNotEmpty(host)) {
//			System.setProperty("java.rmi.server.hostname", host);
//		}

		if (port <= 0) {
			port = DEFAULT_REGISTRY_PORT;
		}

		registry = LocateRegistry.createRegistry(port);
		return registry;
	}

}
