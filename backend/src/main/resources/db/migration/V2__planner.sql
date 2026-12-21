-- Catalogue keys are stable display labels shared by student and career skill links.
create table skill (
 name varchar(60) primary key, resource_url varchar(300) not null, exercise varchar(250) not null
);
create table career_path (
 name varchar(60) primary key, description varchar(250) not null
);
create table career_interest (
 career varchar(60) references career_path(name), interest varchar(60), primary key(career,interest)
);
create table career_skill (
 career varchar(60) references career_path(name), skill varchar(60) references skill(name),
 position_no integer not null, required_level integer check(required_level between 1 and 4),
 primary key(career,skill), unique(career,position_no)
);

create table student_profile (
 user_id uuid primary key references app_user(id) on delete cascade,
 full_name varchar(120) not null, degree varchar(120) not null, branch varchar(120) not null,
 academic_year integer not null check(academic_year between 1 and 8),
 daily_minutes integer not null check(daily_minutes between 15 and 720),
 goals varchar(1000) not null, target_date date not null, paused boolean not null,
 selected_career varchar(60) not null references career_path(name)
);
create table student_skill (
 user_id uuid references student_profile(user_id) on delete cascade, skill varchar(60) references skill(name),
 proficiency integer not null check(proficiency between 1 and 4), primary key(user_id,skill)
);
create table student_interest (
 user_id uuid references student_profile(user_id) on delete cascade, interest varchar(80), primary key(user_id,interest)
);
create table preferred_career (
 user_id uuid references student_profile(user_id) on delete cascade, career varchar(60) references career_path(name),
 primary key(user_id,career)
);
create table student_exam (
 user_id uuid references student_profile(user_id) on delete cascade, exam_date date, primary key(user_id,exam_date)
);
create table career_recommendation (
 user_id uuid references student_profile(user_id) on delete cascade, career varchar(60) references career_path(name),
 position_no integer not null check(position_no between 1 and 3),
 met_count integer not null, required_count integer not null check(required_count>0 and met_count between 0 and required_count),
 primary key(user_id,career), unique(user_id,position_no)
);
create table roadmap (
 id uuid primary key, user_id uuid not null references student_profile(user_id) on delete cascade,
 career varchar(60) not null references career_path(name), unique(user_id,career)
);
create table roadmap_task (
 id uuid primary key, roadmap_id uuid not null references roadmap(id) on delete cascade,
 skill varchar(60) not null references skill(name), kind varchar(30) not null,
 title varchar(180) not null, instructions varchar(600) not null, minutes integer not null check(minutes > 0),
 position_no integer not null, scheduled_on date, completed_on date,
 unique(roadmap_id,skill,kind)
);
create index task_order on roadmap_task(roadmap_id,position_no);
create table learning_activity (
 id uuid primary key, user_id uuid not null references student_profile(user_id) on delete cascade,
 occurred_on date not null, minutes integer not null check(minutes between 1 and 1440)
);
create index activity_student_day on learning_activity(user_id,occurred_on);

insert into skill values
 ('Java', 'https://dev.java/learn/', 'Model a student and validate a list of scores'),
 ('SQL', 'https://www.postgresql.org/docs/current/tutorial.html', 'Join enrolments and courses to report completion counts'),
 ('Spring Boot', 'https://spring.io/guides/gs/spring-boot', 'Expose a validated endpoint for campus events'),
 ('REST APIs', 'https://developer.mozilla.org/en-US/docs/Web/HTTP', 'Specify a placement application API with success and failure responses'),
 ('Git', 'https://git-scm.com/book/en/v2', 'Resolve a merge conflict between two feature branches'),
 ('HTML', 'https://developer.mozilla.org/en-US/docs/Web/HTML', 'Create a semantic application form with accessible labels'),
 ('CSS', 'https://developer.mozilla.org/en-US/docs/Web/CSS', 'Build a responsive card grid with visible focus indicators'),
 ('JavaScript', 'https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide', 'Filter a list of internships by skill and location'),
 ('React', 'https://react.dev/learn', 'Build a searchable course list with an empty state'),
 ('TypeScript', 'https://www.typescriptlang.org/docs/', 'Model request states as a discriminated union'),
 ('Python', 'https://docs.python.org/3/tutorial/', 'Parse a CSV of attendance records and summarise absences'),
 ('Statistics', 'https://www.itl.nist.gov/div898/handbook/', 'Compare the mean and median of a sample with outliers'),
 ('Machine Learning', 'https://scikit-learn.org/stable/user_guide.html', 'Train and evaluate a classifier on an open dataset'),
 ('Deep Learning', 'https://pytorch.org/tutorials/', 'Compare validation loss for two small neural networks'),
 ('Docker', 'https://docs.docker.com/get-started/', 'Containerise a local app with a health check'),
 ('AWS', 'https://docs.aws.amazon.com/', 'Diagram a least-privilege file upload flow with S3'),
 ('Kubernetes', 'https://kubernetes.io/docs/tutorials/', 'Write a deployment manifest and configure readiness probes'),
 ('Android', 'https://developer.android.com/courses', 'Implement a Compose screen for tracking study sessions'),
 ('Kotlin', 'https://kotlinlang.org/docs/home.html', 'Use nullable types to safely parse course details'),
 ('Excel', 'https://support.microsoft.com/en-us/excel', 'Create a pivot table from a mock placement dataset'),
 ('Power BI', 'https://learn.microsoft.com/en-us/power-bi/', 'Build a report with a date slicer and an accessible chart'),
 ('Linux', 'https://www.gnu.org/software/bash/manual/', 'Write a shell script that summarises a local application log'),
 ('CI/CD', 'https://docs.github.com/en/actions', 'Write a workflow to build and test a sample project'),
 ('Generative AI', 'https://ai.google.dev/gemini-api/docs', 'Design schema-validated prompts for study suggestions'),
 ('RAG', 'https://docs.spring.io/spring-ai/reference/api/retrieval-augmented-generation.html', 'Compare retrieved passages against cited course answers'),
 ('Spring AI', 'https://docs.spring.io/spring-ai/reference/', 'Connect a Java service to a model through ChatClient'),
 ('JUnit', 'https://junit.org/', 'Write a parameterised test for a registration rule'),
 ('Networking', 'https://developer.mozilla.org/en-US/docs/Web/HTTP/Guides/Overview', 'Trace a browser request through DNS and HTTPS'),
 ('Data Structures', 'https://www.geeksforgeeks.org/dsa/', 'Compare lookup behaviour for a list and hash map'),
 ('Pandas', 'https://pandas.pydata.org/docs/', 'Clean a CSV and group attendance by department'),
 ('Terraform', 'https://developer.hashicorp.com/terraform/tutorials', 'Validate a local module and explain its planned changes'),
 ('Jetpack Compose', 'https://developer.android.com/compose', 'Create a stateful layout with an accessible button'),
 ('Data Visualisation', 'https://matplotlib.org/stable/tutorials/', 'Create a labelled chart of student activity');
insert into career_path values
 ('Java Backend Developer', 'Build secure Java APIs for services that store and process application data.'),
 ('Frontend Developer', 'Create accessible, responsive web interfaces with reusable components.'),
 ('Full Stack Developer', 'Connect React interfaces to Java services and relational databases.'),
 ('AI/ML Engineer', 'Train, evaluate and deploy machine learning models for practical software features.'),
 ('Generative AI Developer', 'Build grounded Java assistants with retrieval, model APIs and response evaluation.'),
 ('Data Analyst', 'Turn business questions into reproducible SQL reports and clear dashboards.'),
 ('Data Scientist', 'Explore data, design experiments and evaluate statistical predictions.'),
 ('Cloud Engineer', 'Design reliable cloud infrastructure, service networks and access controls.'),
 ('DevOps Engineer', 'Automate delivery pipelines and operate containerised applications.'),
 ('Android Developer', 'Build and test native mobile apps with Kotlin and Jetpack Compose.');
insert into career_interest values
 ('Java Backend Developer', 'Backend'),
 ('Java Backend Developer', 'APIs'),
 ('Java Backend Developer', 'Problem solving'),
 ('Frontend Developer', 'Design'),
 ('Frontend Developer', 'Web development'),
 ('Frontend Developer', 'User experience'),
 ('Full Stack Developer', 'Web development'),
 ('Full Stack Developer', 'Backend'),
 ('Full Stack Developer', 'APIs'),
 ('AI/ML Engineer', 'AI'),
 ('AI/ML Engineer', 'Mathematics'),
 ('AI/ML Engineer', 'Problem solving'),
 ('Generative AI Developer', 'AI'),
 ('Generative AI Developer', 'Language models'),
 ('Generative AI Developer', 'Backend'),
 ('Data Analyst', 'Data'),
 ('Data Analyst', 'Business'),
 ('Data Analyst', 'Visualisation'),
 ('Data Scientist', 'Data'),
 ('Data Scientist', 'Mathematics'),
 ('Data Scientist', 'AI'),
 ('Cloud Engineer', 'Cloud'),
 ('Cloud Engineer', 'Infrastructure'),
 ('Cloud Engineer', 'Networking'),
 ('DevOps Engineer', 'Automation'),
 ('DevOps Engineer', 'Cloud'),
 ('DevOps Engineer', 'Infrastructure'),
 ('Android Developer', 'Mobile apps'),
 ('Android Developer', 'Design'),
 ('Android Developer', 'User experience');
insert into career_skill values
 ('Java Backend Developer', 'Java', 0, 3),
 ('Java Backend Developer', 'Git', 1, 2),
 ('Java Backend Developer', 'SQL', 2, 2),
 ('Java Backend Developer', 'REST APIs', 3, 2),
 ('Java Backend Developer', 'Spring Boot', 4, 3),
 ('Java Backend Developer', 'JUnit', 5, 2),
 ('Java Backend Developer', 'Docker', 6, null),
 ('Java Backend Developer', 'Data Structures', 7, null),
 ('Frontend Developer', 'HTML', 0, 2),
 ('Frontend Developer', 'CSS', 1, 3),
 ('Frontend Developer', 'JavaScript', 2, 3),
 ('Frontend Developer', 'React', 3, 3),
 ('Frontend Developer', 'Git', 4, 2),
 ('Frontend Developer', 'TypeScript', 5, null),
 ('Frontend Developer', 'REST APIs', 6, null),
 ('Full Stack Developer', 'HTML', 0, 2),
 ('Full Stack Developer', 'CSS', 1, 2),
 ('Full Stack Developer', 'JavaScript', 2, 2),
 ('Full Stack Developer', 'React', 3, 2),
 ('Full Stack Developer', 'Java', 4, 2),
 ('Full Stack Developer', 'SQL', 5, 2),
 ('Full Stack Developer', 'REST APIs', 6, 2),
 ('Full Stack Developer', 'Spring Boot', 7, 2),
 ('Full Stack Developer', 'Git', 8, null),
 ('Full Stack Developer', 'Docker', 9, null),
 ('AI/ML Engineer', 'Python', 0, 3),
 ('AI/ML Engineer', 'Statistics', 1, 2),
 ('AI/ML Engineer', 'Pandas', 2, 2),
 ('AI/ML Engineer', 'Machine Learning', 3, 3),
 ('AI/ML Engineer', 'Deep Learning', 4, 2),
 ('AI/ML Engineer', 'Docker', 5, 2),
 ('AI/ML Engineer', 'Git', 6, null),
 ('AI/ML Engineer', 'SQL', 7, null),
 ('Generative AI Developer', 'Java', 0, 2),
 ('Generative AI Developer', 'REST APIs', 1, 2),
 ('Generative AI Developer', 'Spring Boot', 2, 2),
 ('Generative AI Developer', 'Generative AI', 3, 3),
 ('Generative AI Developer', 'Spring AI', 4, 2),
 ('Generative AI Developer', 'RAG', 5, 3),
 ('Generative AI Developer', 'SQL', 6, null),
 ('Generative AI Developer', 'Docker', 7, null),
 ('Data Analyst', 'Excel', 0, 3),
 ('Data Analyst', 'SQL', 1, 3),
 ('Data Analyst', 'Statistics', 2, 2),
 ('Data Analyst', 'Power BI', 3, 2),
 ('Data Analyst', 'Data Visualisation', 4, 2),
 ('Data Analyst', 'Python', 5, null),
 ('Data Analyst', 'Pandas', 6, null),
 ('Data Scientist', 'Python', 0, 3),
 ('Data Scientist', 'SQL', 1, 2),
 ('Data Scientist', 'Statistics', 2, 3),
 ('Data Scientist', 'Pandas', 3, 3),
 ('Data Scientist', 'Data Visualisation', 4, 2),
 ('Data Scientist', 'Machine Learning', 5, 3),
 ('Data Scientist', 'Deep Learning', 6, null),
 ('Data Scientist', 'Git', 7, null),
 ('Cloud Engineer', 'Linux', 0, 2),
 ('Cloud Engineer', 'Networking', 1, 3),
 ('Cloud Engineer', 'AWS', 2, 3),
 ('Cloud Engineer', 'Docker', 3, 2),
 ('Cloud Engineer', 'Terraform', 4, 2),
 ('Cloud Engineer', 'Kubernetes', 5, null),
 ('Cloud Engineer', 'Git', 6, null),
 ('DevOps Engineer', 'Linux', 0, 3),
 ('DevOps Engineer', 'Git', 1, 2),
 ('DevOps Engineer', 'Networking', 2, 2),
 ('DevOps Engineer', 'Docker', 3, 3),
 ('DevOps Engineer', 'CI/CD', 4, 3),
 ('DevOps Engineer', 'Kubernetes', 5, 2),
 ('DevOps Engineer', 'Terraform', 6, null),
 ('DevOps Engineer', 'AWS', 7, null),
 ('Android Developer', 'Kotlin', 0, 3),
 ('Android Developer', 'Android', 1, 3),
 ('Android Developer', 'Jetpack Compose', 2, 2),
 ('Android Developer', 'REST APIs', 3, 2),
 ('Android Developer', 'Git', 4, 2),
 ('Android Developer', 'Java', 5, null),
 ('Android Developer', 'JUnit', 6, null);

