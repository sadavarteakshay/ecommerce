package com.ecommerce.product.demo;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.product.demo.inheritance.joined.JtMentor;
import com.ecommerce.product.demo.inheritance.joined.JtStudent;
import com.ecommerce.product.demo.inheritance.joined.JtUser;
import com.ecommerce.product.demo.inheritance.mappedsuperclass.MsMentor;
import com.ecommerce.product.demo.inheritance.singletable.StMentor;
import com.ecommerce.product.demo.inheritance.singletable.StStudent;
import com.ecommerce.product.demo.inheritance.singletable.StUser;
import com.ecommerce.product.demo.inheritance.tableperclass.TpcMentor;
import com.ecommerce.product.demo.inheritance.tableperclass.TpcStudent;
import com.ecommerce.product.demo.inheritance.tableperclass.TpcUser;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

/** Persists one hierarchy per strategy and shows what polymorphic queries can and cannot do. */
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class InheritanceDemoTest {

    @Autowired
    private EntityManager em;

    @Test
    void mappedSuperclassGivesEachChildItsOwnTable() {
        MsMentor mentor = new MsMentor();
        mentor.setName("Asha");
        em.persist(mentor);
        em.flush();

        assertThat(mentor.getId()).isNotNull();
        assertThat(em.createQuery("select m from MsMentor m").getResultList()).hasSize(1);
    }

    @Test
    void singleTableQueriesParentAndChildren() {
        StMentor mentor = new StMentor();
        mentor.setName("Asha");
        StStudent student = new StStudent();
        student.setName("Ravi");
        em.persist(mentor);
        em.persist(student);
        em.flush();

        assertThat(em.createQuery("select u from StUser u", StUser.class).getResultList()).hasSize(2);
        assertThat(em.createQuery("select s from StStudent s").getResultList()).hasSize(1);
    }

    @Test
    void joinedTableQueriesParentAndChildren() {
        JtMentor mentor = new JtMentor();
        mentor.setName("Asha");
        JtStudent student = new JtStudent();
        student.setName("Ravi");
        em.persist(mentor);
        em.persist(student);
        em.flush();

        assertThat(em.createQuery("select u from JtUser u", JtUser.class).getResultList()).hasSize(2);
    }

    @Test
    void tablePerClassQueriesParentWithUnion() {
        TpcMentor mentor = new TpcMentor();
        mentor.setName("Asha");
        TpcStudent student = new TpcStudent();
        student.setName("Ravi");
        em.persist(mentor);
        em.persist(student);
        em.flush();

        assertThat(em.createQuery("select u from TpcUser u", TpcUser.class).getResultList()).hasSize(2);
    }
}
