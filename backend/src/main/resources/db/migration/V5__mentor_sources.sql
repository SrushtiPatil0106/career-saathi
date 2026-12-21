create table mentor_source (
    title varchar(100) primary key,
    url varchar(400) not null unique,
    lesson varchar(700) not null
);
insert into mentor_source(title,url,lesson) values
('Java collections','https://dev.java/learn/api/collections-framework/','Use a list for ordered items, a set to prevent duplicates and a map to associate keys with values. Compare how each handles repeated names.'),
('Spring Boot REST services','https://spring.io/guides/gs/rest-service','A REST controller maps an HTTP request to a Java method. Return a record and check the JSON response with and without optional parameters.'),
('SQL joins','https://www.postgresql.org/docs/current/tutorial-join.html','An inner join returns matching rows. A left join keeps unmatched rows from the left table too. Try listing all students, including those without a placement application.'),
('Frontend curriculum','https://developer.mozilla.org/en-US/curriculum/','Start with semantic HTML and responsive CSS. Add JavaScript interactions and verify keyboard navigation.'),
('Full stack development','https://fullstackopen.com/en/','Connect a React interface to a REST API, persist the data and test the complete request path.'),
('Machine learning basics','https://developers.google.com/machine-learning/crash-course','Compare a baseline with a regression or classification model. Use held-out data to check generalisation and discuss errors.'),
('Statistics and data analysis','https://pandas.pydata.org/docs/getting_started/intro_tutorials/','Load a table, inspect types and missing values, then group observations. Explain what one plot shows and its limitations.'),
('Cloud fundamentals','https://aws.amazon.com/training/learn-about/cloud-practitioner/','Compare compute, storage and networking options. Explain access controls and estimate costs before deploying.'),
('Generative AI embeddings','https://ai.google.dev/gemini-api/docs/embeddings','Represent queries and documents in the same vector space. Retrieve relevant passages and check generated claims against them.'),
('Data structures and algorithms','https://ocw.mit.edu/courses/6-006-introduction-to-algorithms-spring-2020/','Compare data structures by operation cost. Trace a sorting algorithm and justify its time complexity.'),
('Resume preparation','https://capd.mit.edu/channels/create-a-resume-cv-or-cover-letter/','Tailor your CV to the role. Write bullets describing your actions, tools and verifiable outcomes. Only include results you can support.'),
('Interview preparation','https://capd.mit.edu/channels/prepare-for-an-interview/','Prepare an example of solving a problem. Explain the situation, your task, your actions and the result.'),
('Project portfolio','https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/customizing-your-repository/about-readmes','Document your project with its purpose, setup, example usage and support information. Check the instructions in a clean checkout.');
