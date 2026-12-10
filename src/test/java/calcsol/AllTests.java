package calcsol;

import org.junit.runner.RunWith;
import org.junit.runners.Suite;

import calcsol.logic.LogicTest;
import calcsol.model.ModelTest;
import calcsol.storage.StorageTest;

/**
 * Runs every automated test:  java -cp ... org.junit.runner.JUnitCore calcsol.AllTests
 */
@RunWith(Suite.class)
@Suite.SuiteClasses({ModelTest.class, LogicTest.class, StorageTest.class})
public class AllTests {
}
