package test.rmi;

import java.lang.management.ManagementFactory;

public final class RmiDemoConfig {
	public static final String HOST = "127.0.0.1";
	public static final int PORT = 11099;
	public static final String SERVICE_NAME = "DemoRemoteService";

	private RmiDemoConfig() {
	}

	public static String currentProcessName() {
		return ManagementFactory.getRuntimeMXBean().getName();
	}
}
