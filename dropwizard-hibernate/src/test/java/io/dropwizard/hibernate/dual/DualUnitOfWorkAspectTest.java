package io.dropwizard.hibernate.dual;

import io.dropwizard.hibernate.HibernateBundle;
import io.dropwizard.hibernate.UnitOfWork;
import io.dropwizard.hibernate.UnitOfWorkAspect;
import org.hibernate.CacheMode;
import org.hibernate.FlushMode;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.context.internal.ManagedSessionContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class DualUnitOfWorkAspectTest {

    private SessionFactory primaryFactory;
    private SessionFactory readerFactory;
    private Session primarySession;
    private Session readerSession;
    private DualSessionFactory dualSessionFactory;
    private Map<String, SessionFactory> sessionFactories;

    @BeforeEach
    public void setUp() {
        primaryFactory = mock(SessionFactory.class);
        readerFactory = mock(SessionFactory.class);
        primarySession = mock(Session.class);
        readerSession = mock(Session.class);
        when(primaryFactory.openSession()).thenReturn(primarySession);
        when(readerFactory.openSession()).thenReturn(readerSession);
        when(primaryFactory.getCurrentSession()).thenReturn(primarySession);
        when(readerFactory.getCurrentSession()).thenReturn(readerSession);
        when(primarySession.getSessionFactory()).thenReturn(primaryFactory);
        when(readerSession.getSessionFactory()).thenReturn(readerFactory);
        when(primarySession.getCacheMode()).thenReturn(CacheMode.NORMAL);
        when(readerSession.getCacheMode()).thenReturn(CacheMode.NORMAL);
        when(primarySession.getHibernateFlushMode()).thenReturn(FlushMode.AUTO);
        when(readerSession.getHibernateFlushMode()).thenReturn(FlushMode.AUTO);
        when(readerSession.isDefaultReadOnly()).thenReturn(true);
        dualSessionFactory = new DualSessionFactory(primaryFactory, readerFactory);
        sessionFactories = Map.of(HibernateBundle.DEFAULT_NAME, dualSessionFactory);
    }

    @AfterEach
    public void tearDown() {
        ManagedSessionContext.unbind(primaryFactory);
        ManagedSessionContext.unbind(readerFactory);
    }

    @Test
    public void nestedUnitOfWorkJoinsTheOuterSession() {
        UnitOfWorkAspect outer = new UnitOfWorkAspect(sessionFactories);
        outer.beforeStart(unitOfWork(false));
        assertThat(ManagedSessionContext.hasBind(primaryFactory)).isTrue();

        UnitOfWorkAspect nested = new UnitOfWorkAspect(sessionFactories);
        nested.beforeStart(unitOfWork(false));
        nested.afterEnd();
        nested.onFinish();

        // the nested unit of work must not close or unbind the outer session
        verify(primarySession, never()).close();
        assertThat(ManagedSessionContext.hasBind(primaryFactory)).isTrue();
        assertThat(dualSessionFactory.getCurrentSession()).isSameAs(primarySession);

        outer.afterEnd();
        outer.onFinish();
        verify(primarySession).close();
        assertThat(ManagedSessionContext.hasBind(primaryFactory)).isFalse();
    }

    @Test
    public void nestedReadOnlyUnitOfWorkRestoresThePrimaryFactory() {
        UnitOfWorkAspect outer = new UnitOfWorkAspect(sessionFactories);
        outer.beforeStart(unitOfWork(false));

        UnitOfWorkAspect nested = new UnitOfWorkAspect(sessionFactories);
        nested.beforeStart(unitOfWork(true));
        assertThat(dualSessionFactory.current()).isSameAs(readerFactory);
        nested.afterEnd();
        nested.onFinish();

        assertThat(dualSessionFactory.current()).isSameAs(primaryFactory);
        assertThat(ManagedSessionContext.hasBind(readerFactory)).isFalse();
        assertThat(ManagedSessionContext.hasBind(primaryFactory)).isTrue();
        assertThat(dualSessionFactory.getCurrentSession()).isSameAs(primarySession);

        outer.afterEnd();
        outer.onFinish();
        assertThat(ManagedSessionContext.hasBind(primaryFactory)).isFalse();
    }

    private UnitOfWork unitOfWork(boolean readOnly) {
        UnitOfWork unitOfWork = mock(UnitOfWork.class);
        when(unitOfWork.value()).thenReturn(HibernateBundle.DEFAULT_NAME);
        when(unitOfWork.readOnly()).thenReturn(readOnly);
        when(unitOfWork.transactional()).thenReturn(false);
        when(unitOfWork.cacheMode()).thenReturn(CacheMode.NORMAL);
        when(unitOfWork.flushMode()).thenReturn(FlushMode.AUTO);
        return unitOfWork;
    }
}
