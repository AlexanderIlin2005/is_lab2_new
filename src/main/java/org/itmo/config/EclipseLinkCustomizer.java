// src/main/java/org/itmo/config/EclipseLinkCustomizer.java
package org.itmo.config;

import org.eclipse.persistence.config.SessionCustomizer;
import org.eclipse.persistence.sessions.Session;
import org.eclipse.persistence.sessions.DatasourceLogin;
import org.eclipse.persistence.sessions.DefaultConnector; // Убедитесь, что этот импорт есть
// import org.eclipse.persistence.sessions.JNDIConnector; // Нам не нужен этот импорт, но он может помочь

import javax.sql.DataSource;

public class EclipseLinkCustomizer implements SessionCustomizer {

    @Override
    public void customize(Session session) {
        // Мы работаем с ServerSession (субклассом Session), который используется для пулов

        if (session.getDatasourceLogin() instanceof DatasourceLogin login) {

            // Если EclipseLink почему-то решил использовать JNDIConnector,
            // мы принудительно заменяем его на DefaultConnector.
            // DatasourceLogin должен быть настроен Spring'ом использовать dataSource
            // после того, как мы ему укажем использовать правильный Connector.

            // КРИТИЧЕСКИЙ ШАГ: Принудительно заменяем Connector.
            login.setConnector(new DefaultConnector());

            System.out.println("EclipseLinkCustomizer: JNDIConnector принудительно заменен на DefaultConnector. JNDI отключен.");
        }
    }
}