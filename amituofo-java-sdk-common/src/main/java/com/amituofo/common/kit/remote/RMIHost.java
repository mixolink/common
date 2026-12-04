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

	private RMIHost(boolean isLocalhost, int port) throws RemoteException {
		createRegistry(isLocalhost, port);
	}

	public static RMIHost create(int port) throws RemoteException {
		return create(false, port);
	}

	public static RMIHost create(boolean isLocalhost, int port) throws RemoteException {
		if (instance == null) {
			instance = new RMIHost(isLocalhost, port);
		}
		return instance;
	}

	public static void stop() throws NoSuchObjectException {
		if (instance != null) {
			boolean unexported = UnicastRemoteObject.unexportObject(instance.registry, true);
			instance = null;
		}
	}

	private Registry createRegistry(boolean isLocalhost, int port) throws RemoteException {
//		if (StringUtils.isNotEmpty(host)) {
//			System.setProperty("java.rmi.server.hostname", host);
//		}

		if (port <= 0) {
			port = DEFAULT_REGISTRY_PORT;
		}

		if (isLocalhost) {
			// 1. 设置系统主机名属性
			System.setProperty("java.rmi.server.hostname", "127.0.0.1");
			LocalRMIServerSocketFactory localFactory = new LocalRMIServerSocketFactory();

			// 2. 限制 Registry 仅监听 127.0.0.1
			// 注意：客户端工厂传 null 即可（默认即使用标准的 Socket 连接）
			registry = LocateRegistry.createRegistry(port, null, localFactory);
		} else {
			registry = LocateRegistry.createRegistry(port);
		}

		return registry;
	}

}
