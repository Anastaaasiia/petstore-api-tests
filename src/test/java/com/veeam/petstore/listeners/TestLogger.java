package com.veeam.petstore.listeners;

import com.veeam.petstore.annotations.Bug;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.lang.reflect.Method;

/**
 * Prints a readable header per test so console logs are easy to scan.
 * Registered via @Listeners on BaseTest so it fires on every launch type
 * (single method, single class, or full suite) — not only suite runs.
 * On failure of a @Bug-tagged test, also prints the linked Jira ticket.
 */
public class TestLogger implements ITestListener {

    private static final Logger log = LoggerFactory.getLogger(TestLogger.class);

    @Override
    public void onTestStart(ITestResult result) {
        log.info("START: {}", result.getMethod().getMethodName());
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        log.info("PASS:  {}", result.getMethod().getMethodName());
    }

    @Override
    public void onTestFailure(ITestResult result) {
        log.error("FAIL:  {}", result.getMethod().getMethodName(), result.getThrowable());

        Bug bug = result.getMethod()
                .getConstructorOrMethod()
                .getMethod()
                .getAnnotation(Bug.class);
        if (bug != null) {
            log.error("Known defect — Jira: {}", bug.jiraLink());
        }
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        log.warn("SKIP:  {}", result.getMethod().getMethodName());
    }
}
