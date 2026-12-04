package com.amituofo.common.kit.remote;
import java.io.IOException;
import java.io.Serializable;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.rmi.server.RMIServerSocketFactory;

// 注意：必须实现 Serializable，否则对象导出可能失败
public class LocalRMIServerSocketFactory implements RMIServerSocketFactory, Serializable {
    @Override
    public ServerSocket createServerSocket(int port) throws IOException {
        // 第三个参数 backlog 设为 50，第四个参数显式传入 127.0.0.1
        return new ServerSocket(port, 50, InetAddress.getByName("127.0.0.1"));
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof LocalRMIServerSocketFactory;
    }

    @Override
    public int hashCode() {
        return LocalRMIServerSocketFactory.class.hashCode();
    }
}