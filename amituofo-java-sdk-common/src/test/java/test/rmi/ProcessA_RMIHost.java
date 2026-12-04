package test.rmi;

import java.util.concurrent.CountDownLatch;

import com.amituofo.common.kit.remote.RMIHost;

/**
 * 进程 A：仅启动 RMIHost 作为注册中心，不 bind 任何服务。
 */
public class ProcessA_RMIHost {

	public static void main(String[] args) throws Exception {
		String proc = RmiDemoConfig.currentProcessName();
		System.out.println("[Process A - " + proc + "] 正在启动 RMIHost，端口: " + RmiDemoConfig.PORT);

		// 仅创建 Registry，不绑定任何远程对象
		RMIHost.create(false, RmiDemoConfig.PORT);

		System.out.println("[Process A - " + proc + "] RMIHost 已启动 (" + RmiDemoConfig.HOST + ":" + RmiDemoConfig.PORT + ")，未 bind 任何服务，等待客户端连接...");

		CountDownLatch latch = new CountDownLatch(1);
		Runtime.getRuntime().addShutdownHook(new Thread(() -> {
			try {
				RMIHost.stop();
				System.out.println("[Process A - " + proc + "] RMIHost 已停止。");
			} catch (Exception e) {
				e.printStackTrace();
			} finally {
				latch.countDown();
			}
		}));

		latch.await();
	}
}
